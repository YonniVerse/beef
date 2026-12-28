package mg.beef.app.feature.choose.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.domain.toSearchText
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.Segments
import mg.beef.app.feature.addplace.ui.rememberLocationRequest
import mg.beef.app.feature.choose.domain.DrawRequest
import mg.beef.app.feature.choose.domain.DrawSource
import mg.beef.app.feature.choose.domain.Radius
import mg.beef.app.feature.choose.domain.askedBy
import mg.beef.app.feature.choose.domain.candidatesOf
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.session.domain.Crew

private const val SEARCH_LENGTH = 60

class DrawExits(
    val onClose: () -> Unit,
    val onOpenPlace: (String) -> Unit,
    val onPickPoint: () -> Unit,
    val onProposeOuting: (String) -> Unit
)

/** Laisser faire le hasard : parmi quoi tirer, puis le tirage par-dessus. */
@Composable
fun DrawPage(places: List<Place>, crew: Crew, viewModel: ChooseViewModel, uiState: ChooseUiState, exits: DrawExits) {
    val request = uiState.request
    val asked = remember(places, request, uiState.point) { places.askedBy(request, uiState.point) }
    val candidates = remember(asked, request) { asked.candidatesOf(request) }
    val search = rememberTextFieldState()
    LocateForDraw(viewModel, uiState)
    Box {
        // Sous le tirage, TalkBack ne doit lire que lui.
        val reading = if (uiState.draw == null) Modifier else Modifier.clearAndSetSemantics { }
        PageFrame(stringResource(R.string.draw_title), exits.onClose, reading, action = {
            DrawAction(candidates, onDraw = { viewModel.draw(candidates) }, exits.onOpenPlace)
        }) {
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp)) {
                item(key = "source") {
                    SourceChoice(uiState, hasBarsToKeep = asked.any { it.type == PlaceType.BAR }, viewModel::ask)
                }
                item(key = "say") { DrawSentence(uiState, candidates, exits.onPickPoint) }
                if (request.source == DrawSource.SELECTION) {
                    item(key = "search") { SelectionSearch(search) }
                    checkRows(places.named(search.text.toString()), uiState, viewModel::ask)
                } else {
                    items(candidates, key = { it.id }) { place ->
                        PlaceRow(place, uiState.point, onOpen = { exits.onOpenPlace(place.id) })
                    }
                }
            }
        }
        uiState.draw?.let { draw ->
            DrawStage(draw, crew, viewModel::closeDraw, onAgain = {
                viewModel.draw(candidates)
            }, exits.onOpenPlace, exits.onProposeOuting)
        }
    }
}

/** Avec un seul lieu, tirer au sort ne servirait à rien. */
@Composable
private fun DrawAction(candidates: List<Place>, onDraw: () -> Unit, onOpenPlace: (String) -> Unit) {
    val single = candidates.singleOrNull()
    val text = when {
        single != null -> stringResource(R.string.draw_see_only)
        candidates.isEmpty() -> stringResource(R.string.draw_start_empty)
        else -> stringResource(R.string.draw_start, placeCount(candidates.size))
    }
    BeefButton(text, { if (single != null) onOpenPlace(single.id) else onDraw() }, isEnabled = candidates.isNotEmpty())
}

private fun List<Place>.named(typed: String): List<Place> {
    val query = typed.toSearchText()
    return filter { !it.isClosed && query in it.name.toSearchText() }
}

private fun LazyListScope.checkRows(shown: List<Place>, uiState: ChooseUiState, onAsk: (DrawRequest) -> Unit) =
    items(shown, key = { it.id }) { place ->
        PlaceCheckRow(place, uiState.point, place.id in uiState.request.selectedIds) {
            onAsk(uiState.request.toggled(place.id))
        }
    }

private fun DrawRequest.toggled(placeId: String): DrawRequest =
    copy(selectedIds = if (placeId in selectedIds) selectedIds - placeId else selectedIds + placeId)

/** La position n'est demandée que si la personne choisit de tirer autour d'elle. */
@Composable
private fun LocateForDraw(viewModel: ChooseViewModel, uiState: ChooseUiState) {
    val ask = rememberLocationRequest { isAllowed ->
        if (isAllowed) viewModel.locateIfUnknown() else viewModel.onLocationRefused()
    }
    val isNeeded = uiState.request.source == DrawSource.AROUND && uiState.here is Here.Unknown
    LaunchedEffect(isNeeded) { if (isNeeded) ask() }
}

@Composable
private fun SourceChoice(uiState: ChooseUiState, hasBarsToKeep: Boolean, onAsk: (DrawRequest) -> Unit) {
    val request = uiState.request
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Segments(
            labels = listOf(R.string.draw_favorites, R.string.draw_around, R.string.draw_selection)
                .map { stringResource(it) },
            selected = request.source.ordinal,
            onSelect = { onAsk(request.copy(source = DrawSource.entries[it])) }
        )
        if (request.source == DrawSource.AROUND && uiState.point != null) {
            Segments(
                labels = Radius.entries.map { stringResource(it.label) },
                selected = request.radius.ordinal,
                onSelect = { onAsk(request.copy(radius = Radius.entries[it])) }
            )
        }
        if (request.source != DrawSource.SELECTION && hasBarsToKeep) {
            val toggle = Modifier.toggleable(request.hasBars, role = Role.Checkbox) {
                onAsk(request.copy(hasBars = it))
            }
            ChoiceChip(stringResource(R.string.draw_with_bars), request.hasBars, toggle)
        }
    }
}

/** Ce qui manque pour tirer, ou pourquoi c'est inutile. */
@Composable
private fun DrawSentence(uiState: ChooseUiState, candidates: List<Place>, onPickPoint: () -> Unit) {
    val needsPoint = uiState.request.source == DrawSource.AROUND && uiState.point == null
    val sentence = when {
        candidates.size == 1 && uiState.request.source != DrawSource.SELECTION ->
            stringResource(R.string.draw_only_one, candidates.first().name)

        uiState.request.source == DrawSource.SELECTION && candidates.size < 2 -> stringResource(R.string.draw_pick_two)

        candidates.isNotEmpty() -> null

        uiState.request.source == DrawSource.FAVORITES -> stringResource(R.string.draw_no_favorite)

        needsPoint && uiState.here is Here.Searching -> stringResource(R.string.around_searching)

        needsPoint -> stringResource(R.string.draw_no_position)

        else -> stringResource(R.string.around_none)
    }
    Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        sentence?.let {
            Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = BeefText.action)
        }
        if (needsPoint) {
            BeefButton(stringResource(R.string.around_pick_point), onPickPoint, style = ButtonStyle.QUIET)
        }
    }
}

@Composable
private fun SelectionSearch(state: TextFieldState) = BeefField(
    state = state,
    label = stringResource(R.string.draw_selection_label),
    maxLength = SEARCH_LENGTH,
    onSubmit = { },
    modifier = Modifier.padding(bottom = 8.dp),
    isSearch = true
)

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.R
import mg.beef.app.core.domain.toSearchText
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.ButtonState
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
    val onProposeOuting: (String) -> Unit,
    val onPlay: () -> Unit = { }
)

/** Laisser faire le hasard : parmi quoi tirer, puis le tirage par-dessus. [tastes] ne se lit que si on les demande. */
@Composable
fun DrawPage(
    places: List<Place>,
    crew: Crew,
    viewModel: ChooseViewModel,
    uiState: ChooseUiState,
    exits: DrawExits,
    tastes: @Composable () -> TasteDrawViewModel = { viewModel(factory = TasteDrawViewModel.Factory) }
) {
    val request = uiState.request
    val asked = remember(places, request, uiState.point) { places.askedBy(request, uiState.point) }
    val possible = remember(asked, request) { asked.candidatesOf(request) }
    val candidates =
        if (request.isByTaste) rememberTasteCandidates(possible, uiState, crew, tastes()) else DrawCandidates(possible)
    // Pendant le calcul des goûts, relancer attend : tirer sans eux trahirait la demande.
    val draw = { if (candidates.isReady) viewModel.draw(candidates.places, candidates.byTaste) }
    val search = rememberTextFieldState()
    LocateForDraw(viewModel, uiState)
    Box {
        // Sous le tirage, TalkBack ne doit lire que lui.
        val reading = if (uiState.draw == null) Modifier else Modifier.clearAndSetSemantics { }
        PageFrame(stringResource(R.string.draw_title), exits.onClose, reading, action = {
            DrawAction(candidates, onDraw = draw, exits.onOpenPlace)
        }) {
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp)) {
                item(key = "source") {
                    SourceChoice(uiState, hasBarsToKeep = asked.any { it.type == PlaceType.BAR }, viewModel::ask)
                }
                item(key = "taste") {
                    TasteChoice(request, crew, candidates.littleKnownIds, viewModel::ask, exits.onPlay)
                }
                item(key = "say") {
                    val isReduced = candidates.places.size < possible.size
                    DrawSentence(uiState, candidates.places, isReduced, exits.onPickPoint)
                }
                if (request.source == DrawSource.SELECTION) {
                    item(key = "search") { SelectionSearch(search) }
                    checkRows(places.named(search.text.toString()), uiState, viewModel::ask)
                } else {
                    placeRows(candidates.places, uiState, exits.onOpenPlace)
                }
            }
        }
        uiState.draw?.let {
            DrawStage(it, crew, viewModel::closeDraw, draw, exits.onOpenPlace, exits.onProposeOuting)
        }
    }
}

/** Avec un seul lieu, tirer au sort ne servirait à rien. */
@Composable
private fun DrawAction(candidates: DrawCandidates, onDraw: () -> Unit, onOpenPlace: (String) -> Unit) {
    val single = candidates.places.singleOrNull()
    val text = when {
        single != null -> stringResource(R.string.draw_see_only)
        candidates.places.isEmpty() -> stringResource(R.string.draw_start_empty)
        else -> stringResource(R.string.draw_start, placeCount(candidates.places.size))
    }
    BeefButton(
        text = text,
        onClick = { if (single != null) onOpenPlace(single.id) else onDraw() },
        isEnabled = candidates.isReady && candidates.places.isNotEmpty(),
        // Garde ses couleurs pendant le calcul des goûts.
        state = if (candidates.isReady) ButtonState.READY else ButtonState.WAITING
    )
}

private fun List<Place>.named(typed: String): List<Place> {
    val query = typed.toSearchText()
    return filter { !it.isClosed && query in it.name.toSearchText() }
}

private fun LazyListScope.placeRows(shown: List<Place>, uiState: ChooseUiState, onOpen: (String) -> Unit) =
    items(shown, key = { it.id }) { place -> PlaceRow(place, uiState.point, onOpen = { onOpen(place.id) }) }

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

@Composable
private fun SelectionSearch(state: TextFieldState) = BeefField(
    state = state,
    label = stringResource(R.string.draw_selection_label),
    maxLength = SEARCH_LENGTH,
    onSubmit = { },
    modifier = Modifier.padding(bottom = 8.dp),
    isSearch = true
)

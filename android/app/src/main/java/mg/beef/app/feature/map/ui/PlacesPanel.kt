package mg.beef.app.feature.map.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PanelParts
import mg.beef.app.core.ui.PanelStop
import mg.beef.app.core.ui.PullPanel
import mg.beef.app.core.ui.PullPanelState
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.core.ui.isWideWindow
import mg.beef.app.core.ui.nameLines
import mg.beef.app.feature.choose.domain.PlaceFilter
import mg.beef.app.feature.choose.ui.QuietAction
import mg.beef.app.feature.choose.ui.placeCount
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew

/** [here] reste nul tant que la personne n'a pas demandé sa position. [typed] vient du champ de recherche. */
data class PlacesPanelContent(
    val places: List<Place>,
    val crew: Crew,
    val here: GeoPoint? = null,
    val typed: String = "",
    val filter: PlaceFilter = PlaceFilter()
)

/** [onAddPlace] reçoit le nom cherché, ou un texte vide. */
class PlacesPanelActions(
    val onOpenPlace: (String) -> Unit,
    val onFilter: (PlaceFilter) -> Unit,
    val onAddPlace: (String) -> Unit,
    val onAround: () -> Unit,
    val onDraw: () -> Unit
)

/** Les lieux sur le plan : un panneau que l'on tire ou, téléphone couché, une colonne toujours ouverte. */
@Composable
fun PlacesPanel(
    state: PullPanelState,
    content: PlacesPanelContent,
    actions: PlacesPanelActions,
    modifier: Modifier = Modifier
) {
    val lazyList = rememberLazyListState()
    val lines = rememberPlaceLines(content)
    val list = @Composable { header: (@Composable () -> Unit)? ->
        PlaceLinesList(lines, content, actions, lazyList, Modifier.imePadding(), header)
    }
    LaunchedEffect(content.typed, content.filter) { if (!lines.isBrowsing) lazyList.scrollToItem(0) }
    if (isWideWindow()) {
        PlacesColumn(lines, actions, modifier, list)
        return
    }
    val scope = rememberCoroutineScope()
    val goTo: (PanelStop) -> Unit = { stop -> scope.launch { state.goTo(stop) } }
    LaunchedEffect(state.stop) { if (state.stop == PanelStop.SUMMARY) lazyList.scrollToItem(0) }
    BackHandler(enabled = state.stop != PanelStop.SUMMARY) { goTo(PanelStop.SUMMARY) }
    PullPanel(
        state = state,
        description = stringResource(R.string.panel_name),
        parts = PanelParts(
            header = {
                PanelHeader(lines, state.stop, goTo, onSeeAll = {
                    goTo(PanelStop.FULL)
                    scope.launch { lazyList.showFrom(lines.allIndex) }
                })
            },
            footer = { if (!lines.offersNamedPlace) AddPlaceFooter { actions.onAddPlace("") } },
            list = { list(null) }
        ),
        modifier = modifier
    )
}

private suspend fun LazyListState.showFrom(index: Int) =
    if (BeefMotion.isAllowed()) animateScrollToItem(index) else scrollToItem(index)

/** Couché, la hauteur manque : l'ajout est à côté du titre. En grand texte, les deux défilent avec la liste. */
@Composable
private fun PlacesColumn(
    lines: PlaceLines,
    actions: PlacesPanelActions,
    modifier: Modifier,
    list: @Composable (header: (@Composable () -> Unit)?) -> Unit
) {
    Column(modifier.fillMaxSize().background(ColorPair.BODY.background)) {
        if (isLargeText()) {
            list {
                Column(Modifier.padding(vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
                    PanelTitle(lines, hasDetail = false)
                    ColumnAdd(lines, actions)
                }
            }
        } else {
            val placed = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).heightIn(min = 52.dp)
            Row(placed, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                PanelTitle(lines, Modifier.weight(1f), hasDetail = false)
                ColumnAdd(lines, actions)
            }
            Box(Modifier.weight(1f)) { list(null) }
        }
    }
}

@Composable
private fun ColumnAdd(lines: PlaceLines, actions: PlacesPanelActions) {
    if (!lines.offersNamedPlace) {
        QuietAction(stringResource(R.string.add_place_title), { actions.onAddPlace("") }, icon = R.drawable.ic_add)
    }
}

/** Les boutons font tout ce que fait le doigt. En grand texte, à deux, ils passent dessous. */
@Composable
private fun PanelHeader(lines: PlaceLines, stop: PanelStop, goTo: (PanelStop) -> Unit, onSeeAll: () -> Unit) {
    val placed = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
    if (isLargeText() && stop != PanelStop.SUMMARY) {
        Column(placed, Arrangement.spacedBy(8.dp)) {
            PanelTitle(lines, hasDetail = false)
            StopButtons(stop, goTo, onSeeAll)
        }
    } else {
        Row(placed.heightIn(min = 52.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            // Le détail cède sa place aux deux boutons ou, en grand texte, au plan : la liste commence par lui.
            PanelTitle(lines, Modifier.weight(1f), hasDetail = stop != PanelStop.HALF && !isLargeText())
            StopButtons(stop, goTo, onSeeAll)
        }
    }
}

@Composable
private fun PanelTitle(lines: PlaceLines, modifier: Modifier = Modifier, hasDetail: Boolean) {
    if (!lines.isBrowsing) {
        val count = modifier.semantics {
            heading()
            liveRegion = LiveRegionMode.Polite
        }
        Text(placeCount(lines.found.size), count, style = BeefText.cardTitle)
        return
    }
    val first = lines.ideas.toResume.firstOrNull()
    Column(modifier) {
        val title = if (first == null) R.string.panel_start else R.string.panel_resume
        Text(stringResource(title), Modifier.semantics { heading() }, style = BeefText.cardTitle)
        if (!hasDetail) return@Column
        val detail = if (first == null) {
            stringResource(R.string.panel_start_reason)
        } else {
            val left = first.leftCount
            val sentence = pluralStringResource(R.plurals.dishes_left, left, left)
            stringResource(R.string.place_kind_and_address, first.name, sentence)
        }
        Text(detail, color = ColorPair.SECONDARY.foreground, maxLines = nameLines(), overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StopButtons(stop: PanelStop, goTo: (PanelStop) -> Unit, onSeeAll: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (stop == PanelStop.SUMMARY) {
            QuietAction(stringResource(R.string.panel_open_list), onClick = { goTo(PanelStop.HALF) })
            return@Row
        }
        if (stop == PanelStop.HALF) {
            QuietAction(stringResource(R.string.panel_open_all), onClick = onSeeAll)
        }
        val spoken = stringResource(R.string.panel_back_to_map_spoken)
        QuietAction(
            text = stringResource(R.string.panel_back_to_map),
            onClick = { goTo(PanelStop.SUMMARY) },
            modifier = Modifier.semantics { contentDescription = spoken }
        )
    }
}

@Composable
private fun AddPlaceFooter(onAdd: () -> Unit) {
    QuietAction(
        text = stringResource(R.string.add_place_title),
        onClick = onAdd,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        icon = R.drawable.ic_add
    )
}

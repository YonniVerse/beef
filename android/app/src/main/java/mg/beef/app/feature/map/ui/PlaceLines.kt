package mg.beef.app.feature.map.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.feature.choose.domain.FoundPlace
import mg.beef.app.feature.choose.domain.PlaceIdeas
import mg.beef.app.feature.choose.domain.findIdeas
import mg.beef.app.feature.choose.ui.FilterChips
import mg.beef.app.feature.choose.ui.NothingFound
import mg.beef.app.feature.choose.ui.OtherWays
import mg.beef.app.feature.choose.ui.PlaceRow
import mg.beef.app.feature.choose.ui.SectionTitle
import mg.beef.app.feature.choose.ui.rememberSearch
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.fansSentence

/** Le bouton fixe du bas ne cache jamais le dernier lieu. */
private val ListPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 84.dp)
private const val TITLE = "title"
private const val PLACE = "place"

/** Lignes prêtes à montrer. [isBrowsing] : ni recherche ni filtre, les idées passent d'abord. */
class PlaceLines(
    val ideas: PlaceIdeas,
    val found: List<FoundPlace>,
    val isBrowsing: Boolean,
    private val isNamed: Boolean = false
) {
    /** La liste vide propose déjà d'ajouter le nom cherché. */
    val offersNamedPlace: Boolean get() = found.isEmpty() && isNamed

    /** Rang des filtres, où commence la liste entière : après les idées, leurs titres et les boutons. */
    val allIndex: Int
        get() = if (isBrowsing) ideas.toResume.size + titled(ideas.toStart) + titled(ideas.wanted) + 1 else 0

    private fun titled(places: List<Place>): Int = if (places.isEmpty()) 0 else places.size + 1
}

@Composable
fun rememberPlaceLines(content: PlacesPanelContent): PlaceLines {
    val search = rememberSearch(content.places, content.here)
    val ideas = remember(search) { search.find("").map { it.place }.findIdeas() }
    return remember(search, content.typed, content.filter) {
        val isBrowsing = content.typed.isBlank() && content.filter.isEmpty
        PlaceLines(ideas, search.find(content.typed, content.filter), isBrowsing, content.typed.isNotBlank())
    }
}

@Composable
fun PlaceLinesList(
    lines: PlaceLines,
    content: PlacesPanelContent,
    actions: PlacesPanelActions,
    state: LazyListState,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null
) {
    LazyColumn(modifier, state, ListPadding) {
        if (header != null) item(key = "header", contentType = "header") { header() }
        if (lines.isBrowsing) {
            ideas(lines.ideas, content, actions)
            item(key = "ways", contentType = "ways") {
                OtherWays(actions.onAround, actions.onDraw, actions.onBudget, Modifier.padding(top = 18.dp))
            }
        }
        item(key = "filters", contentType = "filters") { FilterChips(content.filter, actions.onFilter) }
        if (lines.found.isEmpty() && !lines.isBrowsing) {
            item(key = "none", contentType = "none") {
                NothingFound(content.typed.trim(), content.filter, actions.onFilter, actions.onAddPlace)
            }
        } else {
            allPlaces(lines, content, actions)
        }
    }
}

private fun LazyListScope.ideas(ideas: PlaceIdeas, content: PlacesPanelContent, actions: PlacesPanelActions) {
    // Le titre « À reprendre » est déjà celui du panneau.
    section("resume", null, ideas.toResume) { place ->
        val left = place.leftCount
        val detail = pluralStringResource(R.plurals.dishes_left_of, left, left, place.countedCount)
        PlaceRow(place, content.here, { actions.onOpenPlace(place.id) }, detail = detail, hasProgress = true)
    }
    section("start", R.string.panel_ready_menus, ideas.toStart) { place ->
        val detail = pluralStringResource(R.plurals.dishes_to_taste, place.countedCount, place.countedCount)
        PlaceRow(place, content.here, { actions.onOpenPlace(place.id) }, detail = detail)
    }
    section("wanted", R.string.search_wanted, ideas.wanted) { place ->
        PlaceRow(place, content.here, { actions.onOpenPlace(place.id) }, detail = place.fansSentence(content.crew))
    }
}

/** Un même lieu peut figurer dans deux parties : la clé porte aussi le nom de la partie. */
private fun LazyListScope.section(
    name: String,
    @StringRes title: Int?,
    places: List<Place>,
    row: @Composable (Place) -> Unit
) {
    if (places.isEmpty()) return
    if (title != null) item(key = name, contentType = TITLE) { SectionTitle(stringResource(title)) }
    items(places, key = { "$name-${it.id}" }, contentType = { PLACE }) { row(it) }
}

private fun LazyListScope.allPlaces(lines: PlaceLines, content: PlacesPanelContent, actions: PlacesPanelActions) {
    // Pendant une recherche, le titre du panneau dit déjà combien de lieux répondent.
    if (lines.isBrowsing) {
        val title = if (content.here == null) R.string.search_all else R.string.panel_all_near
        item(key = "all", contentType = TITLE) { SectionTitle(stringResource(title)) }
    }
    items(lines.found, key = { it.place.id }, contentType = { PLACE }) { (place, dishName) ->
        val detail = dishName?.let { stringResource(R.string.search_dish, it) }
        PlaceRow(place, content.here, { actions.onOpenPlace(place.id) }, detail = detail)
    }
}

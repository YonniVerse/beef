package mg.beef.app.feature.choose.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.feature.addplace.data.canLocate
import mg.beef.app.feature.choose.domain.FoundPlace
import mg.beef.app.feature.choose.domain.PlaceSearch
import mg.beef.app.feature.choose.domain.Radius
import mg.beef.app.feature.choose.domain.around
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.ui.fansSentence
import mg.beef.app.feature.place.ui.label
import mg.beef.app.feature.session.domain.Crew

private const val SEARCH_LENGTH = 60
private const val SHOWN_FAVORITES = 3

class SearchExits(
    val onClose: () -> Unit,
    val onOpenPlace: (String) -> Unit,
    val onAround: () -> Unit,
    val onDraw: () -> Unit,
    val onAddPlace: (String) -> Unit
)

/** Chercher un lieu, un plat ou un type. Tout se passe sur le téléphone, à chaque lettre. */
@Composable
fun SearchPage(
    places: List<Place>,
    crew: Crew,
    viewModel: ChooseViewModel,
    uiState: ChooseUiState,
    exits: SearchExits
) {
    val field = rememberTextFieldState()
    val typed = field.text.toString()
    val search = rememberSearch(places, uiState.point)
    val found = remember(search, typed, uiState.filter) { search.find(typed, uiState.filter) }
    val list = rememberLazyListState()
    LocateIfAllowed(viewModel)
    LaunchedEffect(typed, uiState.filter) { list.scrollToItem(0) }
    PageFrame(stringResource(R.string.search_title), exits.onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SearchField(field, Modifier.padding(horizontal = 20.dp))
            LazyColumn(state = list, contentPadding = PaddingValues(horizontal = 20.dp)) {
                item(key = "ways") { OtherWays(exits) }
                item(key = "filters") { FilterChips(uiState.filter, viewModel::filter) }
                when {
                    typed.isBlank() && uiState.filter.isEmpty -> ideas(found, uiState.point, crew, exits.onOpenPlace)

                    found.isEmpty() -> item(key = "none") {
                        NothingFound(typed.trim(), uiState.filter, viewModel::filter, exits.onAddPlace)
                    }

                    else -> results(found, uiState.point, exits.onOpenPlace)
                }
            }
        }
    }
}

@Composable
private fun rememberSearch(places: List<Place>, here: GeoPoint?): PlaceSearch {
    val typeNames = PlaceType.entries.associateWith { stringResource(it.label) }
    val pizzeria = stringResource(R.string.type_pizzeria)
    return remember(places, here, typeNames, pizzeria) {
        val ordered = here?.let { center -> places.around(center, Radius.CITY).map { it.place } } ?: places
        PlaceSearch(ordered) { place ->
            listOfNotNull(typeNames[place.type], pizzeria.takeIf { place.servesPizza })
        }
    }
}

/** L'accès n'est pas demandé ici : sans lui, la recherche marche quand même. */
@Composable
private fun LocateIfAllowed(viewModel: ChooseViewModel) {
    val context = LocalContext.current
    LaunchedEffect(viewModel) { if (context.canLocate()) viewModel.locateIfUnknown() }
}

@Composable
private fun SearchField(state: TextFieldState, modifier: Modifier) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var hasFocused by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!hasFocused) focus.requestFocus()
        hasFocused = true
    }
    BeefField(
        state = state,
        label = stringResource(R.string.search_label),
        maxLength = SEARCH_LENGTH,
        onSubmit = { focusManager.clearFocus() },
        modifier = modifier.focusRequester(focus)
    )
}

/** Avant de taper : ce dont la bande a envie, puis le reste. */
private fun LazyListScope.ideas(all: List<FoundPlace>, here: GeoPoint?, crew: Crew, onOpen: (String) -> Unit) {
    val wanted = all.map { it.place }.filter { it.fanIds.isNotEmpty() }.sortedByDescending { it.fanIds.size }
    if (wanted.isNotEmpty()) {
        item(key = "wanted") { SectionTitle(stringResource(R.string.search_wanted)) }
        items(wanted.take(SHOWN_FAVORITES), key = { "wanted-${it.id}" }) { place ->
            PlaceRow(place, here, onOpen = { onOpen(place.id) }, detail = place.fansSentence(crew))
        }
    }
    item(key = "near") {
        SectionTitle(stringResource(if (here == null) R.string.search_all else R.string.search_near))
    }
    items(all, key = { it.place.id }) { found -> PlaceRow(found.place, here, onOpen = { onOpen(found.place.id) }) }
}

private fun LazyListScope.results(found: List<FoundPlace>, here: GeoPoint?, onOpen: (String) -> Unit) {
    item(key = "count") {
        SectionTitle(placeCount(found.size), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
    items(found, key = { it.place.id }) { (place, dishName) ->
        val detail = dishName?.let { stringResource(R.string.search_dish, it) }
        PlaceRow(place, here, onOpen = { onOpen(place.id) }, detail = detail)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) = Text(
    text = text,
    modifier = modifier.padding(top = 18.dp, bottom = 6.dp).semantics { heading() },
    style = BeefText.cardTitle
)

@Composable
private fun OtherWays(exits: SearchExits) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 12.dp)) {
        QuietAction(stringResource(R.string.around_title), exits.onAround, Modifier.weight(1f))
        QuietAction(stringResource(R.string.draw_action), exits.onDraw, Modifier.weight(1f))
    }
}

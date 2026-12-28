package mg.beef.app.feature.map.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.core.ui.isShortWindow
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.PlacesUiState
import mg.beef.app.feature.session.domain.Crew

class MapActions(
    val onSelect: (String) -> Unit,
    val onFocus: (String) -> Unit,
    val onFocused: () -> Unit,
    val onOpen: (Place, Rect?) -> Unit,
    val onFavorite: (Place) -> Unit,
    val top: TopActions
)

class TopActions(
    val onOpenCrew: () -> Unit,
    val onOpenNotifications: () -> Unit,
    val onSearch: () -> Unit,
    val onAdd: () -> Unit
)

/** [dock] est la barre du bas, commune aux onglets : sa hauteur compte dans la zone cachée du plan. */
@Composable
fun MapScreen(
    crew: Crew,
    uiState: PlacesUiState,
    unreadCount: Int,
    actions: MapActions,
    dock: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val camera = remember { MapCamera() }
    var cover by remember { mutableStateOf(MapCover()) }
    LaunchedEffect(camera.map, cover) { camera.keepClear(cover) }

    Box(modifier.fillMaxSize()) {
        PlaceMap(camera, uiState, actions.onFocus, Modifier.fillMaxSize())
        MapControls(
            onCover = { change -> cover = change(cover) },
            top = { TopControls(crew, unreadCount, actions.top, it) },
            cards = {
                if (uiState.places.isNotEmpty()) LinkedCards(camera, crew, uiState, actions)
                if (uiState.isLoaded && uiState.places.isEmpty()) {
                    MapPanel { Text(stringResource(R.string.places_waiting)) }
                }
            },
            dock = dock
        )
    }
}

@Composable
private fun LinkedCards(camera: MapCamera, crew: Crew, uiState: PlacesUiState, actions: MapActions) {
    val places = uiState.places
    val pager = rememberPagerState { places.size }
    LinkCardsToMap(pager, camera, places, uiState.focusedId, actions.onSelect, actions.onFocused)
    PlaceCards(pager, places, crew, isCompact = isShortWindow(), actions.onOpen, actions.onFavorite)
}

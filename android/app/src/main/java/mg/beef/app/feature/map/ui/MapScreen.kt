package mg.beef.app.feature.map.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mg.beef.app.core.ui.PanelStop
import mg.beef.app.feature.choose.ui.ChooseUiState
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.PlacesUiState
import mg.beef.app.feature.session.domain.Crew

/** Le repère monte d'autant au-dessus de son point. */
private val PinHeight = 80.dp

/** [choose] porte la position et les filtres de l'accueil. */
class MapContent(
    val crew: Crew,
    val places: PlacesUiState,
    val choose: ChooseUiState = ChooseUiState(),
    val status: CrewStatus = CrewStatus()
)

/** [onSelect] reçoit le lieu dont montrer la fiche, ou rien pour la fermer. */
class MapActions(
    val onSelect: (String?) -> Unit,
    val onOpen: (Place, Rect?) -> Unit,
    val onFavorite: (Place) -> Unit,
    val location: LocationActions,
    val panel: PlacesPanelActions,
    val top: TopActions
)

/** [onAnswer] dit si la personne donne accès à sa position. [onListOpened] ne la demande jamais. */
class LocationActions(val onAnswer: (Boolean) -> Unit, val onListOpened: () -> Unit)

class TopActions(val onOpenCrew: () -> Unit, val onOpenNotifications: () -> Unit)

/** Le plan, et par-dessus la recherche, le panneau des lieux et [dock], la barre commune aux onglets. */
@Composable
fun MapScreen(content: MapContent, actions: MapActions, dock: @Composable () -> Unit, modifier: Modifier = Modifier) {
    val camera = remember { MapCamera() }
    val sheets = rememberMapSheets()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val events = PlaceMapEvents(
        onTouch = { touched ->
            focusManager.clearFocus()
            actions.onSelect(sheets.touch(touched))
        },
        onMovedByHand = {
            if (sheets.panel.stop == PanelStop.HALF) scope.launch { sheets.panel.goTo(PanelStop.SUMMARY) }
        }
    )
    ShowSelected(camera, sheets.cover, content.places.selected)
    Box(modifier.fillMaxSize()) {
        PlaceMap(camera, content.places, content.choose.point, events, Modifier.fillMaxSize())
        MapHome(content, sheets, camera, actions, dock)
    }
}

/** Les marges d'abord : les poser arrêterait un mouvement déjà lancé vers le lieu. */
@Composable
private fun ShowSelected(camera: MapCamera, cover: MapCover, selected: Place?) {
    val pinHeight = with(LocalDensity.current) { PinHeight.toPx() }
    LaunchedEffect(camera.map, cover, selected?.id) {
        camera.keepClear(cover)
        selected?.let { camera.reveal(it.position, cover, pinHeight) }
    }
}

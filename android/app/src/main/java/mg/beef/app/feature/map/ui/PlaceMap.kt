package mg.beef.app.feature.map.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.LocalPhotoLoader
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.PlacesUiState
import mg.beef.app.feature.place.ui.tone

private val TouchRadius = 28.dp

/** Le plan et ses lieux. Un appui près d'un point le choisit ; ailleurs, il ne change rien. */
@Composable
fun PlaceMap(camera: MapCamera, uiState: PlacesUiState, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val touchRadius = with(LocalDensity.current) { TouchRadius.toPx() }
    val fontScale = LocalDensity.current.fontScale
    var layers by remember { mutableStateOf<PlaceLayers?>(null) }
    CityMap(
        camera = camera,
        options = remember { CityMapOptions() },
        events = CityMapEvents(
            onTap = { touch -> camera.placeNear(touch, uiState.places, touchRadius)?.let { onSelect(it.id) } },
            onStyleReady = { layers = PlaceLayers(it, fontScale) }
        ),
        modifier = modifier
    )
    layers?.let { PlaceMarkers(it, uiState.places, uiState.selected) }
}

@Composable
private fun PlaceMarkers(layers: PlaceLayers, places: List<Place>, selected: Place?) {
    val context = LocalContext.current
    val photoLoader = LocalPhotoLoader.current
    val ring = ColorPair.TASTED_SPOT_RING.background
    LaunchedEffect(layers, places) { layers.showPlaces(places) }
    LaunchedEffect(layers, selected, ring) {
        if (selected == null) return@LaunchedEffect
        val photo = selected.photo?.let { photoLoader.load(it) }
        layers.showSelected(
            selected,
            createPlacePin(context, PinLook(photo?.bitmap, selected.name, selected.tone, ring))
        )
    }
}

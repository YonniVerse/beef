package mg.beef.app.feature.map.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.LocalPhotoLoader
import mg.beef.app.core.ui.tick
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.PlacesUiState
import mg.beef.app.feature.place.ui.tone

private val TouchRadius = 28.dp
private const val PIN_MIN_SCALE = 0.3f

/** Le plan et ses lieux. Un appui près d'un point le choisit ; ailleurs, il ne change rien. */
@Composable
fun PlaceMap(camera: MapCamera, uiState: PlacesUiState, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val touchRadius = with(LocalDensity.current) { TouchRadius.toPx() }
    val fontScale = LocalDensity.current.fontScale
    val haptics = LocalHapticFeedback.current
    val resources = LocalResources.current
    val nameOf = { place: Place ->
        if (place.isClosed) resources.getString(R.string.place_closed_name, place.name) else place.name
    }
    var layers by remember { mutableStateOf<PlaceLayers?>(null) }
    CityMap(
        camera = camera,
        options = remember { CityMapOptions() },
        events = CityMapEvents(
            onTap = { touch ->
                camera.placeNear(touch, uiState.places, touchRadius)
                    ?.takeIf { it.id != uiState.selected?.id }
                    ?.let {
                        haptics.tick()
                        onSelect(it.id)
                    }
            },
            onStyleReady = { layers = PlaceLayers(it, fontScale, nameOf) }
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
    val enter = remember(layers) { Animatable(1f) }
    val leave = remember(layers) { Animatable(0f) }
    var shownId by remember(layers) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var leaveJob by remember(layers) { mutableStateOf<Job?>(null) }

    LaunchedEffect(layers, places) { layers.showPlaces(places) }
    LaunchedEffect(layers, selected, ring) {
        if (selected == null) return@LaunchedEffect
        val photo = selected.photo?.let { photoLoader.load(it) }
        val pin = createPlacePin(context, PinLook(photo?.bitmap, selected.name, selected.tone, ring))
        val isNewSelection = shownId != selected.id
        val isSwitch = layers.showSelected(selected, pin)
        shownId = selected.id
        if (!isNewSelection) return@LaunchedEffect
        if (isSwitch) {
            leaveJob?.cancel()
            leave.snapTo(enter.value)
            leaveJob = scope.launch {
                animatePin(leave, target = 0f) { scale, alpha -> layers.setLeavingLook(scale, alpha) }
                layers.clearLeaving()
            }
        }
        enter.snapTo(0f)
        animatePin(enter, target = 1f) { scale, alpha -> layers.setSelectedLook(scale, alpha) }
    }
}

private suspend fun animatePin(
    progress: Animatable<Float, AnimationVector1D>,
    target: Float,
    apply: (scale: Float, alpha: Float) -> Unit
) {
    val isMotionAllowed = BeefMotion.isAllowed()
    val spec: FiniteAnimationSpec<Float> = if (isMotionAllowed) BeefMotion.state() else BeefMotion.fade()
    val applyProgress: (Float) -> Unit = { value ->
        val scale = if (isMotionAllowed) lerp(PIN_MIN_SCALE, 1f, value) else 1f
        apply(scale, value.coerceIn(0f, 1f))
    }
    applyProgress(progress.value)
    progress.animateTo(target, spec) { applyProgress(value) }
}

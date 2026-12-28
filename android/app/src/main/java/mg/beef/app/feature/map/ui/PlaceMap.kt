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
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.PlacesUiState
import mg.beef.app.feature.place.ui.tone

private val TouchRadius = 28.dp

/** En dessous, un doigt ne sépare pas deux lieux. */
private val SameSpot = 18.dp
private const val PIN_MIN_SCALE = 0.3f

/** [onTouch] reçoit les lieux sous le doigt, le plus proche d'abord, ou rien. */
class PlaceMapEvents(val onTouch: (List<Place>) -> Unit, val onMovedByHand: () -> Unit)

/** Le plan et ses lieux. [here] : où est la personne, si elle l'a demandé. */
@Composable
fun PlaceMap(
    camera: MapCamera,
    uiState: PlacesUiState,
    here: GeoPoint?,
    events: PlaceMapEvents,
    modifier: Modifier = Modifier
) {
    val reach = with(LocalDensity.current) { TouchReach(TouchRadius.toPx(), SameSpot.toPx()) }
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
                val touched = camera.placesNear(touch, uiState.places, reach)
                if (touched.isNotEmpty() && touched.first().id != uiState.selected?.id) haptics.tick()
                events.onTouch(touched)
            },
            onMovedByHand = events.onMovedByHand,
            onStyleReady = { layers = PlaceLayers(it, fontScale, nameOf) }
        ),
        modifier = modifier
    )
    layers?.let { PlaceMarkers(it, uiState.places, uiState.selected) }
    LaunchedEffect(layers, here) { layers?.showHere(here) }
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
    fun leavePrevious() {
        val start = enter.value
        leaveJob?.cancel()
        leaveJob = scope.launch {
            leave.snapTo(start)
            animatePin(leave, target = 0f) { scale, alpha -> layers.setLeavingLook(scale, alpha) }
            layers.clearLeaving()
        }
    }

    LaunchedEffect(layers, selected, ring) {
        if (selected == null) {
            if (shownId == null) return@LaunchedEffect
            layers.clearSelected()
            shownId = null
            leavePrevious()
            return@LaunchedEffect
        }
        val photo = selected.photo?.let { photoLoader.load(it) }
        val pin = createPlacePin(context, PinLook(photo?.bitmap, selected.name, selected.tone, ring))
        val isNewSelection = shownId != selected.id
        val isSwitch = layers.showSelected(selected, pin)
        shownId = selected.id
        if (!isNewSelection) return@LaunchedEffect
        if (isSwitch) leavePrevious()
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

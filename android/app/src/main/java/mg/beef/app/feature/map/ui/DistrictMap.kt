package mg.beef.app.feature.map.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import mg.beef.app.core.ui.OxBlood
import mg.beef.app.feature.map.domain.GeoPoint
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

private val CityCenter = LatLng(-12.2885, 49.2905)

// Plus serré que les tuiles embarquées, pour que les bords de l'écran ne montrent pas de zone sans données.
private val CameraBounds = LatLngBounds.from(latNorth = -12.24, lonEast = 49.31, latSouth = -12.34, lonWest = 49.24)
private const val INITIAL_ZOOM = 13.2
private const val MIN_ZOOM = 12.0
private const val MAX_ZOOM = 18.0

@Composable
fun DistrictMap(uiState: MapUiState, onMapTouch: (GeoPoint) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val currentOnMapTouch by rememberUpdatedState(onMapTouch)
    val mapView = remember { TapMapView(context, createMapOptions(context)) }
    var layers by remember { mutableStateOf<InkLayers?>(null) }

    MapLifecycle(mapView)
    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            map.setLatLngBoundsForCameraTarget(CameraBounds)
            mapView.onTap = { screenPoint ->
                val position = map.projection.fromScreenLocation(screenPoint)
                currentOnMapTouch(GeoPoint(position.longitude, position.latitude))
            }
            map.loadStyle(context) { layers = InkLayers(it) }
        }
    }
    layers?.takeIf { uiState.districts.isNotEmpty() }?.let { InkEffects(it, uiState) }
    AndroidView(factory = { mapView }, modifier = modifier)
}

@Composable
private fun InkEffects(layers: InkLayers, uiState: MapUiState) {
    val scope = rememberCoroutineScope()
    val animator = remember(layers) { InkAnimator(layers, scope).apply { settle(uiState) } }

    LaunchedEffect(layers, uiState.districts) { layers.showDistricts(uiState.districts) }
    LaunchedEffect(animator, uiState.lastTouch) {
        uiState.lastTouch?.let(animator::animate)
    }
}

@Composable
private fun MapLifecycle(mapView: MapView) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> mapView.onCreate(null)
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }
}

private fun createMapOptions(context: Context): MapLibreMapOptions = MapLibreMapOptions.createFromAttributes(context)
    .camera(CameraPosition.Builder().target(CityCenter).zoom(INITIAL_ZOOM).build())
    .minZoomPreference(MIN_ZOOM)
    .maxZoomPreference(MAX_ZOOM)
    .rotateGesturesEnabled(false)
    .tiltGesturesEnabled(false)
    // Deux appuis rapides changent deux fois l'état : ils ne peuvent pas aussi servir à zoomer.
    .doubleTapGesturesEnabled(false)
    .quickZoomGesturesEnabled(false)
    // L'attribution est écrite en toutes lettres sous la carte.
    .attributionEnabled(false)
    .logoEnabled(false)

private fun MapLibreMap.loadStyle(context: Context, onLoaded: (Style) -> Unit) {
    val hatch = createHatchPattern(OxBlood.toArgb(), context.resources.displayMetrics.density)
    setStyle(Style.Builder().fromUri("asset://style.json").withImage("hatch", hatch), onLoaded)
}

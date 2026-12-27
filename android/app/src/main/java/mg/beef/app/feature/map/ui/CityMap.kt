package mg.beef.app.feature.map.ui

import android.content.Context
import android.graphics.PointF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.viewinterop.AndroidView
import mg.beef.app.core.ui.LocalBeefPalette
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.GeoPoint
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.Style

private const val MIN_ZOOM = 12.0
private const val START_ZOOM = 16.0
private const val MAX_ZOOM = 18.0

/** [isLayered] dessine le plan dans la fenêtre, pour l'arrondir ou le poser sur une autre carte. C'est plus lent. */
class CityMapOptions(val start: GeoPoint = CityArea.center, val isLayered: Boolean = false)

class CityMapEvents(
    val onTap: (PointF) -> Unit = {},
    val onMovedByHand: () -> Unit = {},
    val onStyleReady: (Style) -> Unit = {}
)

/** Fond de plan embarqué. Les fiches et les champs donnent les mêmes informations à TalkBack : il est masqué. */
@Composable
fun CityMap(camera: MapCamera, options: CityMapOptions, events: CityMapEvents, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val palette = LocalBeefPalette.current
    val currentEvents by rememberUpdatedState(events)
    // Gardée quand on change d'onglet ou qu'on tourne le téléphone.
    var savedCamera by rememberSaveable {
        mutableStateOf(CameraPosition.Builder().target(options.start.toLatLng()).zoom(START_ZOOM).build())
    }
    val mapView = remember { TapMapView(context, createMapOptions(context, savedCamera, options.isLayered)) }

    MapLifecycle(mapView)
    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            map.setLatLngBoundsForCameraTarget(cameraBounds())
            // Sans les marges : elles dépendent de l'écran et sont remises à chaque ouverture.
            map.addOnCameraIdleListener {
                savedCamera =
                    CameraPosition.Builder().target(map.cameraPosition.target).zoom(map.cameraPosition.zoom).build()
            }
            map.addOnCameraMoveStartedListener { if (it == REASON_API_GESTURE) currentEvents.onMovedByHand() }
            mapView.onTap = { currentEvents.onTap(it) }
            map.setStyle(createMapStyle(context, palette)) { style ->
                camera.map = map
                currentEvents.onStyleReady(style)
            }
        }
    }
    AndroidView(factory = { mapView }, modifier = modifier.clearAndSetSemantics { })
}

private fun cameraBounds() = LatLngBounds.from(
    latNorth = CityArea.northEast.latitude,
    lonEast = CityArea.northEast.longitude,
    latSouth = CityArea.southWest.latitude,
    lonWest = CityArea.southWest.longitude
)

private fun createMapOptions(context: Context, start: CameraPosition, isLayered: Boolean): MapLibreMapOptions =
    MapLibreMapOptions.createFromAttributes(context)
        .camera(start)
        .textureMode(isLayered)
        .minZoomPreference(MIN_ZOOM)
        .maxZoomPreference(MAX_ZOOM)
        .rotateGesturesEnabled(false)
        .tiltGesturesEnabled(false)
        // Un appui choisit un lieu dès que le doigt se lève : attendre un double appui le retarderait.
        .doubleTapGesturesEnabled(false)
        .quickZoomGesturesEnabled(false)
        // L'attribution est écrite en toutes lettres sur la carte.
        .attributionEnabled(false)
        .logoEnabled(false)

package mg.beef.app.feature.map.ui

import android.animation.ValueAnimator
import android.graphics.PointF
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.hypot
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

private const val MOVE_MILLIS = 300

/** Ce que l'écran peut demander au plan. Rien ne se passe tant que la carte n'est pas prête. */
@Stable
class MapCamera {
    var map: MapLibreMap? by mutableStateOf(null)

    val center: GeoPoint? get() = map?.cameraPosition?.target?.let { GeoPoint(it.longitude, it.latitude) }

    fun jumpTo(point: GeoPoint) {
        map?.moveCamera(CameraUpdateFactory.newLatLng(point.toLatLng()))
    }

    fun glideTo(point: GeoPoint) {
        val update = CameraUpdateFactory.newLatLng(point.toLatLng())
        if (ValueAnimator.areAnimatorsEnabled()) map?.easeCamera(update, MOVE_MILLIS) else map?.moveCamera(update)
    }

    /** Pixels cachés par les commandes en haut et les fiches en bas : le centre du plan est au milieu du reste. */
    fun keepClear(top: Int, bottom: Int) {
        map?.moveCamera(CameraUpdateFactory.paddingTo(0.0, top.toDouble(), 0.0, bottom.toDouble()))
    }

    fun placeNear(touch: PointF, places: List<Place>, maxDistance: Float): Place? {
        val projection = map?.projection ?: return null
        return places
            .map { place ->
                val point = projection.toScreenLocation(place.position.toLatLng())
                place to hypot(point.x - touch.x, point.y - touch.y)
            }
            .filter { (_, distance) -> distance <= maxDistance }
            .minByOrNull { (_, distance) -> distance }
            ?.first
    }
}

fun GeoPoint.toLatLng() = LatLng(latitude, longitude)

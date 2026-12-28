package mg.beef.app.feature.map.ui

import android.graphics.PointF
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.hypot
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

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
        if (BeefMotion.isAllowed()) map?.easeCamera(update, BeefMotion.SURFACE_MILLIS) else map?.moveCamera(update)
    }

    /** Change de lieu et d'échelle d'un même mouvement. */
    fun show(point: GeoPoint, zoom: Double) {
        val update = CameraUpdateFactory.newLatLngZoom(point.toLatLng(), zoom)
        if (BeefMotion.isAllowed()) map?.easeCamera(update, BeefMotion.SURFACE_MILLIS) else map?.moveCamera(update)
    }

    /** Le centre du plan est au milieu de ce que les commandes laissent voir. */
    fun keepClear(cover: MapCover) {
        val (left, top, bottom) = cover
        map?.moveCamera(CameraUpdateFactory.paddingTo(left.toDouble(), top.toDouble(), 0.0, bottom.toDouble()))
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

package mg.beef.app.feature.map.ui

import android.graphics.PointF
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

/** Ce que l'écran peut demander au plan. Rien ne se passe tant que la carte n'est pas prête. */
@Stable
class MapCamera {
    var map: MapLibreMap? by mutableStateOf(null)

    private var clearedMap: MapLibreMap? = null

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

    fun zoomBy(step: Double) {
        val update = CameraUpdateFactory.zoomBy(step)
        if (BeefMotion.isAllowed()) map?.easeCamera(update, BeefMotion.SURFACE_MILLIS) else map?.moveCamera(update)
    }

    /**
     * Le centre du plan est au milieu de ce que les commandes laissent voir. Une fois posé, le plan ne bouge plus à
     * l'écran quand elles changent : il prend pour centre ce qui s'y trouve déjà.
     */
    fun keepClear(cover: MapCover) {
        val map = map ?: return
        val (left, top, bottom) = cover
        val position = CameraPosition.Builder(map.cameraPosition)
            .padding(left.toDouble(), top.toDouble(), 0.0, bottom.toDouble())
        if (clearedMap === map) {
            val (x, y) = cover.centerOf(map.width, map.height)
            position.target(map.projection.fromScreenLocation(PointF(x, y)))
        }
        clearedMap = map
        map.moveCamera(CameraUpdateFactory.newCameraPosition(position.build()))
    }

    /** Amène ce point en vue, sans bouger le plan s'il y est déjà. */
    fun reveal(point: GeoPoint, cover: MapCover, pinHeight: Float) {
        val map = map ?: return
        val shown = map.projection.toScreenLocation(point.toLatLng())
        if (!cover.showsPin(Offset(shown.x, shown.y), Size(map.width, map.height), pinHeight)) glideTo(point)
    }

    fun placesNear(touch: PointF, places: List<Place>, reach: TouchReach): List<Place> {
        val projection = map?.projection ?: return emptyList()
        return places.touchedAt(Offset(touch.x, touch.y), reach) { place ->
            projection.toScreenLocation(place.position.toLatLng()).let { Offset(it.x, it.y) }
        }
    }
}

fun GeoPoint.toLatLng() = LatLng(latitude, longitude)

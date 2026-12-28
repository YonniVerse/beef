package mg.beef.app.feature.choose.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.log2
import mg.beef.app.R
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.choose.domain.Radius
import mg.beef.app.feature.map.ui.CityMap
import mg.beef.app.feature.map.ui.CityMapEvents
import mg.beef.app.feature.map.ui.CityMapOptions
import mg.beef.app.feature.map.ui.MapAttribution
import mg.beef.app.feature.map.ui.MapCamera
import mg.beef.app.feature.map.ui.PlaceLayers
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place

private const val EARTH_CIRCUMFERENCE_METERS = 40_075_017.0
private const val TILE_SIZE_DP = 512.0
private const val CITY_ZOOM = 12.5
private const val PICKING_ZOOM = 15.0
private const val CIRCLE_FILL_ALPHA = 0.10f
private val MapHeight = 236.dp

/** Pour choisir un point, le plan est tout ce qui compte. */
private val PickingHeight = 400.dp
private val CircleRadius = 104.dp

@get:StringRes
val Radius.label: Int
    get() = when (this) {
        Radius.CLOSE -> R.string.radius_close
        Radius.WALK -> R.string.radius_walk
        Radius.FAR -> R.string.radius_far
        Radius.CITY -> R.string.radius_city
    }

/** [center] manque tant que la position n'est pas connue. */
data class AroundMapLook(val center: GeoPoint?, val radius: Radius, val isPicking: Boolean)

/** Le cercle garde sa taille, c'est l'échelle du plan qui change dessous. */
@Composable
fun AroundMap(camera: MapCamera, look: AroundMapLook, near: List<Place>) {
    val fontScale = LocalDensity.current.fontScale
    var layers by remember { mutableStateOf<PlaceLayers?>(null) }
    LaunchedEffect(layers, near, look.isPicking) { layers?.showPlaces(if (look.isPicking) emptyList() else near) }
    LaunchedEffect(camera.map, look) {
        val zoom = if (look.isPicking) PICKING_ZOOM else look.radius.zoomFor(CircleRadius)
        camera.show(look.center ?: CityArea.center, zoom)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(if (look.isPicking) PickingHeight else MapHeight)
            .clip(RoundedCornerShape(26.dp))
    ) {
        CityMap(
            camera = camera,
            options = remember { CityMapOptions(look.center ?: CityArea.center, isLayered = true) },
            events = CityMapEvents(onStyleReady = { layers = PlaceLayers(it, fontScale, Place::name) }),
            modifier = Modifier.fillMaxSize()
        )
        // Hors du choix d'un point, le plan ne bouge pas : il resterait centré ailleurs que le cercle.
        if (!look.isPicking) Box(Modifier.fillMaxSize().pointerInput(Unit) { })
        if (!look.isPicking && look.center != null && look.radius != Radius.CITY) RadiusCircle()
        if (look.isPicking || look.center != null) CenterMark()
        MapAttribution(Modifier.align(Alignment.BottomStart).padding(start = 8.dp))
    }
}

@Composable
private fun RadiusCircle() {
    val color = ColorPair.BODY.foreground
    Canvas(Modifier.size(CircleRadius * 2)) {
        drawCircle(color, alpha = CIRCLE_FILL_ALPHA)
        drawCircle(color, style = Stroke(2.dp.toPx()))
    }
}

@Composable
private fun CenterMark() = Box(
    Modifier
        .size(22.dp)
        .shadow(4.dp, CircleShape)
        .background(ColorPair.BODY.foreground)
        .border(4.dp, ColorPair.BODY.background, CircleShape)
)

/** Échelle à laquelle ce rayon mesure [shown] à l'écran. */
private fun Radius.zoomFor(shown: Dp): Double {
    val radiusMeters = meters ?: return CITY_ZOOM
    val metersPerDp = radiusMeters / shown.value
    val cityCircumference = EARTH_CIRCUMFERENCE_METERS * cos(Math.toRadians(CityArea.center.latitude))
    return log2(cityCircumference / (TILE_SIZE_DP * metersPerDp))
}

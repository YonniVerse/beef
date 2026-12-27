package mg.beef.app.feature.place.domain

import kotlin.math.cos
import kotlin.math.hypot

private const val METERS_PER_DEGREE = 111_320.0

data class GeoPoint(val longitude: Double, val latitude: Double) {
    /** À l'échelle d'une ville, la Terre est plate : l'écart avec la formule exacte est négligeable. */
    fun metersTo(other: GeoPoint): Double {
        val east = (other.longitude - longitude) * cos(Math.toRadians(latitude))
        return hypot(east, other.latitude - latitude) * METERS_PER_DEGREE
    }
}

/** Zone couverte par la carte embarquée. */
object CityArea {
    val center = GeoPoint(49.2913, -12.2778)
    val southWest = GeoPoint(49.24, -12.34)
    val northEast = GeoPoint(49.31, -12.24)

    fun contains(point: GeoPoint): Boolean = point.longitude in southWest.longitude..northEast.longitude &&
        point.latitude in southWest.latitude..northEast.latitude
}

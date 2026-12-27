package mg.beef.app.feature.map.domain

data class GeoPoint(val longitude: Double, val latitude: Double)

/** Un quartier peut avoir plusieurs contours fermés : Cap Diego comprend un îlot. */
data class District(val id: String, val name: String, val label: GeoPoint, val outlines: List<List<GeoPoint>>) {
    fun contains(point: GeoPoint): Boolean = outlines.any { it.surrounds(point) }
}

/** Lancer de rayon : un point est dedans si une demi-droite vers l'est coupe le contour un nombre impair de fois. */
private fun List<GeoPoint>.surrounds(point: GeoPoint): Boolean =
    zipWithNext().count { (start, end) -> crossesEastOf(point, start, end) } % 2 == 1

private fun crossesEastOf(point: GeoPoint, start: GeoPoint, end: GeoPoint): Boolean {
    if ((start.latitude > point.latitude) == (end.latitude > point.latitude)) return false
    val ratio = (point.latitude - start.latitude) / (end.latitude - start.latitude)
    return point.longitude < start.longitude + ratio * (end.longitude - start.longitude)
}

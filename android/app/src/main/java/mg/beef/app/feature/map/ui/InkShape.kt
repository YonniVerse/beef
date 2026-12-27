package mg.beef.app.feature.map.ui

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.PathSegment
import kotlin.math.cos
import mg.beef.app.feature.map.domain.District
import mg.beef.app.feature.map.domain.GeoPoint
import mg.beef.app.feature.map.domain.InkBlob
import mg.beef.app.feature.map.domain.PlanePoint
import org.maplibre.geojson.MultiPolygon
import org.maplibre.geojson.Point

private const val METERS_PER_DEGREE = 111_320.0
private const val LINE_END = 2

/** Partie d'un quartier couverte par une encre partie du point [origin]. */
class InkShape(district: District, private val origin: GeoPoint) {
    // À l'échelle d'une ville, une projection plane autour du point touché suffit.
    private val metersPerLongitudeDegree = METERS_PER_DEGREE * cos(Math.toRadians(origin.latitude))
    private val planeOutlines = district.outlines.map { outline -> outline.map(::toPlane) }
    private val districtPath = Path().apply { planeOutlines.forEach { addOutline(it) } }
    private val blob = InkBlob(planeOutlines)

    /** Rend `null` si Skia ne sait pas découper cette forme : l'appelant garde alors l'image précédente. */
    fun covered(fraction: Float): MultiPolygon? {
        val blobPath = Path().apply { addOutline(blob.outline(fraction)) }
        val covered = Path()
        if (!covered.op(blobPath, districtPath, PathOperation.Intersect)) return null
        return MultiPolygon.fromLngLats(covered.toRings().map { listOf(it) })
    }

    private fun toPlane(point: GeoPoint) = PlanePoint(
        ((point.longitude - origin.longitude) * metersPerLongitudeDegree).toFloat(),
        ((point.latitude - origin.latitude) * METERS_PER_DEGREE).toFloat()
    )

    private fun toPoint(x: Float, y: Float): Point = Point.fromLngLat(
        origin.longitude + x / metersPerLongitudeDegree,
        origin.latitude + y / METERS_PER_DEGREE
    )

    private fun Path.toRings(): List<List<Point>> {
        val rings = mutableListOf<MutableList<Point>>()
        for (segment in this) {
            val points = segment.points
            when (segment.type) {
                PathSegment.Type.Move -> rings += mutableListOf(toPoint(points[0], points[1]))

                // Un segment commence par son point de départ, déjà ajouté : seule son arrivée compte.
                PathSegment.Type.Line -> rings.last() += toPoint(points[LINE_END], points[LINE_END + 1])

                PathSegment.Type.Close -> rings.last() += rings.last().first()

                else -> Unit
            }
        }
        return rings
    }
}

private fun Path.addOutline(outline: List<PlanePoint>) {
    moveTo(outline.first().x, outline.first().y)
    outline.drop(1).forEach { lineTo(it.x, it.y) }
    close()
}

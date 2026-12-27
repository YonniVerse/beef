package mg.beef.app.feature.map.ui

import mg.beef.app.feature.map.domain.District
import mg.beef.app.feature.map.domain.GeoPoint
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Geometry
import org.maplibre.geojson.MultiPolygon
import org.maplibre.geojson.Point

data class SettledInk(val district: District, val kind: InkKind)

data class MovingInk(val shape: InkShape, val kind: InkKind, val fraction: Float)

/** Sources de `assets/style.json` alimentées par l'application. */
class InkLayers(private val style: Style) {
    fun showDistricts(districts: List<District>) {
        source("districts").setGeoJson(collect(districts) { Feature.fromGeometry(it.toGeometry()) })
        source("district-labels").setGeoJson(
            collect(districts) { district ->
                Feature.fromGeometry(district.label.toPoint()).apply { addStringProperty("name", district.name) }
            }
        )
    }

    fun showSettled(inks: List<SettledInk>) {
        source("settled-ink").setGeoJson(collect(inks) { inkFeature(it.district.toGeometry(), it.kind) })
    }

    /** Seuls les quartiers en mouvement passent ici : c'est la seule source mise à jour à chaque image. */
    fun showMoving(inks: List<MovingInk>) {
        val shapes = inks.map { ink -> ink.kind to (ink.shape.covered(ink.fraction) ?: return) }
        source("moving-ink").setGeoJson(collect(shapes) { (kind, geometry) -> inkFeature(geometry, kind) })
    }

    private fun source(id: String): GeoJsonSource = checkNotNull(style.getSourceAs(id)) { "Source absente : $id" }
}

private fun <T> collect(items: List<T>, toFeature: (T) -> Feature): FeatureCollection =
    FeatureCollection.fromFeatures(items.map(toFeature))

private fun inkFeature(geometry: Geometry, kind: InkKind): Feature =
    Feature.fromGeometry(geometry).apply { addStringProperty("ink", kind.key) }

private fun District.toGeometry(): MultiPolygon =
    MultiPolygon.fromLngLats(outlines.map { outline -> listOf(outline.map { it.toPoint() }) })

private fun GeoPoint.toPoint(): Point = Point.fromLngLat(longitude, latitude)

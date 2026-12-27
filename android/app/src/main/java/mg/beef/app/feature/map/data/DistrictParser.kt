package mg.beef.app.feature.map.data

import mg.beef.app.feature.map.domain.District
import mg.beef.app.feature.map.domain.GeoPoint
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.MultiPolygon

fun parseDistricts(geoJson: String): List<District> =
    FeatureCollection.fromJson(geoJson).features().orEmpty().map(::toDistrict)

private fun toDistrict(feature: Feature): District {
    val label = feature.getProperty("label").asJsonArray
    val polygons = (feature.geometry() as MultiPolygon).coordinates()
    return District(
        id = feature.getStringProperty("id"),
        name = feature.getStringProperty("name"),
        label = GeoPoint(label[0].asDouble, label[1].asDouble),
        outlines = polygons.map { rings -> rings.first().map { GeoPoint(it.longitude(), it.latitude()) } }
    )
}

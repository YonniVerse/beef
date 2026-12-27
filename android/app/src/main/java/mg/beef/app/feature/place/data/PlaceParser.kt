package mg.beef.app.feature.place.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType

@Serializable
private class PlaceRecord(
    val osmId: String,
    val name: String,
    val type: String,
    val latitude: Double,
    val longitude: Double,
    val cuisines: List<String>
)

fun parsePlaces(json: String): List<Place> = Json.decodeFromString<List<PlaceRecord>>(json).map { record ->
    Place(
        id = record.osmId,
        name = record.name,
        type = PlaceType.entries.first { it.code == record.type },
        position = GeoPoint(record.longitude, record.latitude),
        servesPizza = record.cuisines.any { "pizza" in it }
    )
}

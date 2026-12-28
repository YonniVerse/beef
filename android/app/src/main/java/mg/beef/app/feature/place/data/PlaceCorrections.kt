package mg.beef.app.feature.place.data

import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonPrimitive
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.PlaceEntity
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.feature.place.domain.Place

private const val NAME = "name"
private const val TYPE = "type"
private const val ADDRESS = "address"
private const val LATITUDE = "latitude"
private const val LONGITUDE = "longitude"

/** Seulement ce qui a changé. La position part entière, et une adresse vidée s'envoie nulle. */
fun changesBetween(before: Place, after: Place): Map<String, JsonElement> = buildMap {
    if (before.name != after.name) put(NAME, JsonPrimitive(after.name))
    if (before.type != after.type) put(TYPE, JsonPrimitive(after.type.code))
    if (before.address != after.address) put(ADDRESS, JsonPrimitive(after.address))
    if (before.position != after.position) {
        put(LATITUDE, JsonPrimitive(after.position.latitude))
        put(LONGITUDE, JsonPrimitive(after.position.longitude))
    }
}

/**
 * Les lieux reçus, avec par-dessus mes corrections encore dans la file. Un refus n'a donc rien à remettre en place. À
 * appeler dans une transaction.
 */
suspend fun BeefDatabase.readCorrectedPlaces(): List<PlaceEntity> {
    val corrections = pending.ofKinds(listOf(EntryKind.CORRECT_PLACE))
        .groupBy({ it.subjectId }, { BeefJson.decodeFromString<JsonObject>(it.body) })
    return places().observePlaces().first().map { place ->
        corrections[place.id].orEmpty().fold(place, PlaceEntity::with)
    }
}

private fun PlaceEntity.with(changes: JsonObject) = copy(
    name = changes[NAME]?.jsonPrimitive?.content ?: name,
    type = changes[TYPE]?.jsonPrimitive?.content ?: type,
    address = if (ADDRESS in changes) changes.getValue(ADDRESS).jsonPrimitive.contentOrNull else address,
    latitude = changes[LATITUDE]?.jsonPrimitive?.double ?: latitude,
    longitude = changes[LONGITUDE]?.jsonPrimitive?.double ?: longitude
)

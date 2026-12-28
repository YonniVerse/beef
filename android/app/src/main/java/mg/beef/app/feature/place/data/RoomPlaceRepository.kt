package mg.beef.app.feature.place.data

import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.PlacePayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.MenuItemProgress
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.PlaceEntity
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.domain.Refusal
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.menu.data.toDish
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceRepository
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.domain.Spot

private const val PIZZA = "pizza"
private const val SPOT = "spot"
private val DuplicateCodes = setOf("place_already_exists", "menu_item_already_exists")

class RoomPlaceRepository(
    private val database: BeefDatabase,
    private val scheduler: SyncScheduler,
    computeDispatcher: CoroutineDispatcher
) : PlaceRepository {
    private val dao = database.places()

    override val places: Flow<List<Place>> =
        combine(dao.observePlaces(), database.menu().observe(), dao.observePhotos()) { places, menu, photos ->
            val menus = menu.groupBy { it.item.placeId }
            // La photo du repas le plus récent : elle vient en premier.
            val photosByPlace = photos.groupBy({ it.placeId }, { it.thumbnailUrl })
            places.mapNotNull { it.toPlace(menus[it.id].orEmpty(), photosByPlace[it.id]?.first()) }
        }.distinctUntilChanged().flowOn(computeDispatcher)

    override val spots: Flow<List<Spot>> = dao.observePlaces().map { places ->
        places.filter { it.type == SPOT }.map { Spot(it.id, it.name, it.aliases, GeoPoint(it.longitude, it.latitude)) }
    }.distinctUntilChanged().flowOn(computeDispatcher)

    override val refusal: Flow<Refusal?> = database.syncState().observeFirstRefusal().map { refusal ->
        refusal?.let { Refusal(it.id, it.kind, it.label, isDuplicate = it.code in DuplicateCodes) }
    }

    override suspend fun add(place: Place) {
        val payload = place.toPayload()
        database.withTransaction {
            dao.savePlaces(listOf(payload.toRow()))
            database.outbox().add(
                OutboxEntity(
                    crewId = database.crews().currentId(),
                    kind = EntryKind.ADD_PLACE,
                    subjectId = place.id,
                    body = BeefJson.encodeToString(payload)
                )
            )
        }
        scheduler.request()
    }

    override suspend fun dismissRefusal(id: Long) = database.syncState().removeRefusal(id)
}

private fun Place.toPayload() = PlacePayload(id, name, address, type.code, position.latitude, position.longitude)

/** Rend `null` pour un endroit où l'on mange sans commander, ou un type que cette version ne sait pas montrer. */
private fun PlaceEntity.toPlace(menu: List<MenuItemProgress>, photo: String?): Place? {
    val knownType = PlaceType.entries.find { it.code == type } ?: return null
    return Place(
        id = id,
        name = name,
        type = knownType,
        position = GeoPoint(longitude, latitude),
        servesPizza = menu.any { it.item.category == PIZZA },
        address = address,
        photo = photo,
        dishes = menu.map { it.toDish() }
    )
}

package mg.beef.app.feature.place.data

import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonObject
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.PlacePayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.MealExtrasRow
import mg.beef.app.core.data.database.MenuItemProgress
import mg.beef.app.core.data.database.PlaceEntity
import mg.beef.app.core.data.database.queue
import mg.beef.app.core.data.database.requeue
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.domain.Refusal
import mg.beef.app.core.domain.RefusalReason
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.menu.data.toDish
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.MealExtrasRecord
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceContact
import mg.beef.app.feature.place.domain.PlaceOrigin
import mg.beef.app.feature.place.domain.PlaceRepository
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.domain.Spot
import mg.beef.app.feature.place.domain.UsualExtras
import mg.beef.app.feature.place.domain.toUsual

private const val PIZZA = "pizza"
private const val SPOT = "spot"

class RoomPlaceRepository(
    private val database: BeefDatabase,
    private val scheduler: SyncScheduler,
    computeDispatcher: CoroutineDispatcher
) : PlaceRepository {
    private val dao = database.places()

    /** Lus d'un seul bloc avec la file : une correction envoyée la quitte au moment où elle rejoint le lieu. */
    private val rows: Flow<List<PlaceEntity>> = database.invalidationTracker.createFlow("places", "outbox")
        .map { database.withTransaction { database.readCorrectedPlaces() } }.distinctUntilChanged()

    override val places: Flow<List<Place>> = combine(
        rows,
        database.menu().observe(),
        database.mealPages().observePhotos(),
        observeHabits()
    ) { places, menu, photos, habits ->
        val menuByPlace = menu.groupBy { it.item.placeId }
        val photosByPlace = photos.groupBy({ it.placeId }, { it.thumbnailUrl })
        places.mapNotNull { row ->
            // Celle de l'administration, sinon celle du repas le plus récent, qui vient en premier.
            row.toPlace(
                menuByPlace[row.id].orEmpty(),
                row.photoThumbnailUrl ?: photosByPlace[row.id]?.first()
            )?.with(habits)
        }
    }.distinctUntilChanged().flowOn(computeDispatcher)

    private fun observeHabits(): Flow<CrewHabits> = combine(
        dao.observeFavorites(),
        database.mealPages().observeExtras(),
        database.syncState().observe().map { it?.userId }.distinctUntilChanged()
    ) { favorites, extras, selfId ->
        val fansByPlace = favorites.groupBy({ it.placeId }, { it.userId })
        CrewHabits(selfId, fansByPlace, extras.toUsualByPlace())
    }

    override val spots: Flow<List<Spot>> = dao.observePlaces().map { places ->
        places.filter { it.type == SPOT && !it.isHidden }
            .map { Spot(it.id, it.name, it.aliases, GeoPoint(it.longitude, it.latitude)) }
    }.distinctUntilChanged().flowOn(computeDispatcher)

    override val refusal: Flow<Refusal?> = database.syncState().observeFirstRefusal().map { refusal ->
        refusal?.let { Refusal(it.id, it.kind, it.label, RefusalReason.of(it.code)) }
    }

    override suspend fun add(place: Place) {
        val payload = place.toPayload()
        database.withTransaction {
            dao.savePlaces(listOf(payload.toRow().copy(isFromCommunity = true, isMine = true)))
            database.queue(EntryKind.ADD_PLACE, place.id, BeefJson.encodeToString(payload))
        }
        scheduler.request()
    }

    override suspend fun correct(before: Place, after: Place) {
        val changes = changesBetween(before, after)
        if (changes.isEmpty()) return
        database.queue(EntryKind.CORRECT_PLACE, after.id, JsonObject(changes).toString(), after.id)
        scheduler.request()
    }

    override suspend fun setFavorite(placeId: String, isFavorite: Boolean) {
        val kind = if (isFavorite) EntryKind.ADD_FAVORITE else EntryKind.REMOVE_FAVORITE
        val opposite = if (isFavorite) EntryKind.REMOVE_FAVORITE else EntryKind.ADD_FAVORITE
        database.withTransaction {
            database.outbox().removeEntry(opposite, placeId, placeId)
            database.requeue(kind, placeId, body = "", parentId = placeId)
        }
        scheduler.request()
    }

    override suspend fun dismissRefusal(id: Long) = database.syncState().removeRefusal(id)
}

/** Ce que la bande a envie de faire et ce qu'elle a constaté, par lieu. */
private class CrewHabits(
    val selfId: String?,
    val fansByPlace: Map<String, List<String>>,
    val usualByPlace: Map<String, UsualExtras>
)

private fun Place.with(habits: CrewHabits): Place {
    val fanIds = habits.fansByPlace[id].orEmpty()
    return copy(
        fanIds = fanIds,
        isFavorite = habits.selfId in fanIds,
        usual = habits.usualByPlace[id] ?: UsualExtras()
    )
}

private fun List<MealExtrasRow>.toUsualByPlace(): Map<String, UsualExtras> =
    groupBy({ it.placeId }) { MealExtrasRecord(it.waitMinutes, it.packagingFee, it.deliveryFee) }
        .mapValues { (_, meals) -> meals.toUsual() }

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
        dishes = menu.map { it.toDish() },
        aliases = aliases,
        contact = PlaceContact(phone, openingHours),
        isClosed = isClosed,
        photoCredit = photoCredit.takeIf { photoThumbnailUrl != null },
        largePhoto = photoUrl,
        origin = PlaceOrigin(isFromCommunity, isVerified, isPending, isMine),
        isHidden = isHidden
    )
}

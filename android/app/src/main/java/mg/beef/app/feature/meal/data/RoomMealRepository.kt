package mg.beef.app.feature.meal.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.EntryApi
import mg.beef.app.core.data.api.NewRatingPayload
import mg.beef.app.core.data.api.TastePayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.SeenRevealEntity
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.meal.domain.Criterion
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealRating
import mg.beef.app.feature.meal.domain.MealRepository

/** Une photo reprend de zéro : voir `PhotoProgress`. */
const val EMPTY_PROGRESS = "{}"

class RoomMealRepository(
    private val database: BeefDatabase,
    private val api: EntryApi,
    private val photos: PhotoFiles,
    private val scheduler: SyncScheduler
) : MealRepository {
    private val meals = database.meals()

    private val changes = database.invalidationTracker.createFlow(
        "meals", "meal_participants", "meal_dishes", "meal_dish_eaters", "ratings", "photos",
        "menu_items", "places", "outbox", "seen_reveals", "sync_state"
    )

    // Lu d'un seul bloc : une note envoyée quitte la file au moment où elle rejoint le repas.
    override fun observe(mealId: String): Flow<Meal?> =
        changes.map { database.withTransaction { read(mealId) } }.distinctUntilChanged()

    private suspend fun read(mealId: String): Meal? {
        val details = database.mealPages().details(mealId) ?: return null
        val context = MealContext(
            selfId = database.syncState().current()?.userId.orEmpty(),
            pending = database.outbox().dependents(mealId),
            isRevealSeen = database.mealDrafts().isRevealSeen(mealId),
            photoFile = photos::fileOf
        )
        return details.toMeal(database.mealPages().dishes(mealId), context)
    }

    override suspend fun refresh(mealId: String) {
        val result = api.meal(mealId)
        if (result !is ApiResult.Success) return
        database.withTransaction {
            // La bande a pu changer pendant la demande.
            if (meals.count(mealId) > 0) meals.replace(result.value.toRows())
        }
    }

    override suspend fun rate(mealId: String, rating: MealRating) {
        val body = BeefJson.encodeToString(rating.toPayload())
        database.withTransaction {
            // Seule la dernière correction compte.
            database.outbox().removeEntry(EntryKind.RATE_MEAL, mealId)
            queue(EntryKind.RATE_MEAL, mealId, body, mealId)
        }
        scheduler.request()
    }

    override suspend fun addPhotos(mealId: String, photoIds: List<String>) {
        database.withTransaction { photoIds.forEach { queue(EntryKind.ADD_PHOTO, it, EMPTY_PROGRESS, mealId) } }
        scheduler.request()
    }

    override suspend fun markRevealSeen(mealId: String) = database.mealDrafts().saveSeenReveal(SeenRevealEntity(mealId))

    private suspend fun queue(kind: EntryKind, id: String, body: String, mealId: String) =
        database.outbox().add(OutboxEntity(database.crews().currentId(), kind, id, body, mealId))
}

private fun MealRating.toPayload() = NewRatingPayload(
    tastes = tastes.map { (dishId, score) -> TastePayload(dishId, score) },
    quantity = scores[Criterion.QUANTITY],
    price = scores[Criterion.PRICE],
    ambiance = scores[Criterion.AMBIANCE],
    welcome = scores[Criterion.WELCOME],
    service = scores[Criterion.SERVICE],
    comment = comment.ifEmpty { null }
)

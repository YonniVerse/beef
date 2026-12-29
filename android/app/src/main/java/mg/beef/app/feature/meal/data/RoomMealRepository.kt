package mg.beef.app.feature.meal.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.MealApi
import mg.beef.app.core.data.api.NewRatingPayload
import mg.beef.app.core.data.api.TastePayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.MealDetails
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.RatingDraftEntity
import mg.beef.app.core.data.database.SeenRevealEntity
import mg.beef.app.core.data.database.queue
import mg.beef.app.core.data.database.requeue
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.core.sync.alignRating
import mg.beef.app.core.sync.receiveMeal
import mg.beef.app.feature.meal.domain.Criterion
import mg.beef.app.feature.meal.domain.DishPast
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealGain
import mg.beef.app.feature.meal.domain.MealRating
import mg.beef.app.feature.meal.domain.MealRepository
import mg.beef.app.feature.meal.domain.RatingDraft

/** Une photo reprend de zéro : voir `PhotoProgress`. */
const val EMPTY_PROGRESS = "{}"

class RoomMealRepository(
    private val database: BeefDatabase,
    private val api: MealApi,
    private val photos: PhotoFiles,
    private val scheduler: SyncScheduler
) : MealRepository {
    private val meals = database.meals()

    private val changes = database.invalidationTracker.createFlow(
        "meals", "meal_participants", "meal_aliases", "meal_dish_eaters", "ratings", "photos",
        "menu_items", "places", "outbox", "seen_reveals", "sync_state"
    )

    // Lu d'un seul bloc : une note envoyée quitte la file au moment où elle rejoint le repas.
    override fun observe(mealId: String): Flow<Meal?> =
        changes.map { database.withTransaction { read(database.currentMealId(mealId)) } }.distinctUntilChanged()

    private suspend fun read(mealId: String): Meal? {
        val pending = database.outbox().dependents(mealId)
        val isDeleted = pending.any { it.kind == EntryKind.DELETE_MEAL }
        return database.mealPages().details(mealId)?.takeUnless { isDeleted }?.let { complete(it, pending) }
    }

    private suspend fun complete(details: MealDetails, pending: List<OutboxEntity>): Meal {
        val members = database.crews().members()
        val context = MealContext(
            selfId = database.syncState().current()?.userId.orEmpty(),
            memberNames = members.associate { it.userId to it.name },
            dishNames = database.mealPages().dishNames(details.meal.placeId),
            pending = pending,
            isRevealSeen = database.mealDrafts().isRevealSeen(details.meal.id),
            photoFile = photos::fileOf
        )
        val meal = details.toMeal(context)
        val menu = database.mealPages().menuPast(details.meal.id)
            .map { DishPast(it.id, it.isCounted, it.isTasted, it.wasTastedBefore) }
        return meal.copy(
            spotName = meal.extras.spotId?.let { database.places().nameOf(it) },
            gain = MealGain.of(menu, details.eaters.map { it.menuItemId }.toSet())
        )
    }

    override suspend fun refresh(mealId: String) {
        val result = api.read(mealId)
        if (result !is ApiResult.Success) return
        database.withTransaction {
            // La bande a pu changer pendant la demande.
            if (meals.count(result.value.id) > 0) database.receiveMeal(result.value)
        }
    }

    override suspend fun rate(mealId: String, rating: MealRating) {
        val body = BeefJson.encodeToString(rating.toPayload())
        database.withTransaction {
            val id = database.currentMealId(mealId)
            database.requeue(EntryKind.RATE_MEAL, id, body, id)
            database.alignRating(id)
            database.ratingDrafts.remove(id)
        }
        scheduler.request()
    }

    override suspend fun ratingDraft(mealId: String): RatingDraft? =
        database.ratingDrafts.body(database.currentMealId(mealId))?.let { BeefJson.decodeFromString<RatingDraft>(it) }

    override suspend fun keepRatingDraft(mealId: String, draft: RatingDraft?) = database.withTransaction {
        val id = database.currentMealId(mealId)
        if (draft == null) {
            database.ratingDrafts.remove(id)
        } else {
            database.ratingDrafts.save(RatingDraftEntity(id, BeefJson.encodeToString(draft)))
        }
    }

    override suspend fun addPhotos(mealId: String, photoIds: List<String>) {
        database.withTransaction {
            val id = database.currentMealId(mealId)
            photoIds.forEach { database.queue(EntryKind.ADD_PHOTO, it, EMPTY_PROGRESS, id) }
        }
        scheduler.request()
    }

    /**
     * Envoyée, la photo reste dans la base, cachée tant que la demande attend : un refus la rend donc seul. Pas encore
     * partie, elle quitte la file, et sa copie s'efface avec les photos sans repas : son envoi a pu commencer.
     */
    override suspend fun deletePhoto(mealId: String, photoId: String, isSent: Boolean) {
        database.withTransaction {
            val id = database.currentMealId(mealId)
            if (isSent) {
                database.requeue(EntryKind.DELETE_PHOTO, photoId, body = "", id)
            } else {
                database.outbox().removeEntry(EntryKind.ADD_PHOTO, photoId, id)
            }
        }
        scheduler.request()
    }

    override suspend fun markRevealSeen(mealId: String) =
        database.mealDrafts().saveSeenReveal(SeenRevealEntity(database.currentMealId(mealId)))
}

/** Le serveur a pu réunir ce repas à un autre depuis que la page est ouverte. */
suspend fun BeefDatabase.currentMealId(mealId: String): String = duplicates().mealIdOf(mealId) ?: mealId

private fun MealRating.toPayload() = NewRatingPayload(
    tastes = tastes.map { (dishId, score) -> TastePayload(dishId, score) },
    quantity = scores[Criterion.QUANTITY],
    price = scores[Criterion.PRICE],
    ambiance = scores[Criterion.AMBIANCE],
    welcome = scores[Criterion.WELCOME],
    service = scores[Criterion.SERVICE],
    comment = comment.ifEmpty { null }
)

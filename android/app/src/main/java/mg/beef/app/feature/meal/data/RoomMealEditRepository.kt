package mg.beef.app.feature.meal.data

import androidx.room.withTransaction
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.DishChoicePayload
import mg.beef.app.core.data.api.SharePayload
import mg.beef.app.core.data.api.toWireDate
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.MealDishEaterEntity
import mg.beef.app.core.data.database.queue
import mg.beef.app.core.data.database.requeue
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.core.sync.alignRating
import mg.beef.app.feature.meal.domain.DishChoice
import mg.beef.app.feature.meal.domain.MealEditRepository
import mg.beef.app.feature.meal.domain.MealFacts

/** Le repas reçu ne change pas ici : ce qui attend se superpose à la lecture, et un refus s'efface donc seul. */
class RoomMealEditRepository(private val database: BeefDatabase, private val scheduler: SyncScheduler) :
    MealEditRepository {
    private val outbox = database.outbox()

    /** Jamais écrit dans une ouverture encore en file : elle a pu arriver sans que sa réponse nous parvienne. */
    override suspend fun fillShare(mealId: String, personId: String, dishes: List<DishChoice>) = edit(mealId) { id ->
        val isMine = personId == database.syncState().current()?.userId
        val known = database.mealPages().dishesOf(id, personId)
        val share = SharePayload(database.priced(dishes).map { it.comparedTo(known) }, personId.takeUnless { isMine })
        database.requeue(EntryKind.FILL_SHARE, personId, BeefJson.encodeToString(share), id)
        if (isMine) moveRatingLast(id)
    }

    /** Un partage inchangé ne se redit pas : quelqu'un a pu rejoindre l'assiette depuis, et il en partirait. */
    private fun DishChoicePayload.comparedTo(known: List<MealDishEaterEntity>): DishChoicePayload {
        val received = known.find { it.menuItemId == menuItemId && it.sizeLabel == sizeLabel }?.sharedWith.orEmpty()
        val chosen = sharedWith.orEmpty()
        return copy(sharedWith = chosen.takeIf { it.toSet() != received.toSet() })
    }

    /** Le serveur juge la note d'après les plats qu'il connaît : elle part après eux. */
    private suspend fun moveRatingLast(mealId: String) {
        val rating = outbox.dependents(mealId).lastOrNull { it.kind == EntryKind.RATE_MEAL } ?: return
        database.requeue(EntryKind.RATE_MEAL, mealId, rating.body, mealId)
        database.alignRating(mealId)
    }

    override suspend fun setPresence(mealId: String, isPresent: Boolean) = edit(mealId) { id ->
        val (chosen, opposite) = if (isPresent) {
            EntryKind.JOIN_MEAL to EntryKind.LEAVE_MEAL
        } else {
            EntryKind.LEAVE_MEAL to EntryKind.JOIN_MEAL
        }
        outbox.removeEntry(opposite, id, id)
        database.requeue(chosen, id, EMPTY_BODY, id)
    }

    override suspend fun correct(mealId: String, before: MealFacts, after: MealFacts) {
        val changes = after.toFields().filter { (name, value) -> before.toFields()[name] != value }
        if (changes.isEmpty()) return
        edit(mealId) { id ->
            val waiting = outbox.dependents(id).lastOrNull { it.kind == EntryKind.CORRECT_MEAL }
            val kept = waiting?.let { BeefJson.decodeFromString<JsonObject>(it.body) }.orEmpty()
            database.requeue(EntryKind.CORRECT_MEAL, id, JsonObject(kept + changes).toString(), id)
        }
    }

    override suspend fun delete(mealId: String) = edit(mealId) { id ->
        outbox.removeDependents(id)
        outbox.removeEntry(EntryKind.RECORD_MEAL, id, parentId = null)
        database.queue(EntryKind.DELETE_MEAL, id, EMPTY_BODY, id)
    }

    private suspend fun edit(mealId: String, change: suspend (String) -> Unit) {
        database.withTransaction { change(database.currentMealId(mealId)) }
        scheduler.request()
    }
}

private const val EMPTY_BODY = ""

/** Un champ nul est écrit : il efface la valeur chez le serveur. */
private fun MealFacts.toFields(): Map<String, JsonElement> = mapOf(
    "eatenAt" to JsonPrimitive(eatenAt.toWireDate()),
    "waitMinutes" to JsonPrimitive(extras.waitMinutes),
    "packagingFee" to JsonPrimitive(extras.packagingFee),
    "deliveryFee" to JsonPrimitive(extras.deliveryFee),
    "eatenAtPlaceId" to JsonPrimitive(extras.spotId)
)

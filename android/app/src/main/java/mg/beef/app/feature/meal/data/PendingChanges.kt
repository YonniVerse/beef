package mg.beef.app.feature.meal.data

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.DishChoicePayload
import mg.beef.app.core.data.api.SharePayload
import mg.beef.app.core.data.api.toEpochMillis
import mg.beef.app.core.data.database.MealDetails
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.MealExtras
import mg.beef.app.feature.meal.domain.MealFacts
import mg.beef.app.feature.meal.domain.MealPerson

/** Heure et détails, corrigés de ce qui attend. */
fun MealDetails.factsWith(pending: List<OutboxEntity>): MealFacts {
    val received = MealFacts(
        eatenAt = meal.eatenAt,
        extras = MealExtras(meal.waitMinutes, meal.packagingFee, meal.deliveryFee, meal.eatenAtPlaceId)
    )
    val body = pending.lastOrNull { it.kind == EntryKind.CORRECT_MEAL }?.body ?: return received
    val changes = BeefJson.decodeFromString<JsonObject>(body)
    return MealFacts(
        eatenAt = changes["eatenAt"]?.jsonPrimitive?.contentOrNull?.toEpochMillis() ?: received.eatenAt,
        extras = MealExtras(
            waitMinutes = changes.read("waitMinutes", received.extras.waitMinutes) { it.jsonPrimitive.intOrNull },
            packagingFee = changes.read("packagingFee", received.extras.packagingFee) { it.jsonPrimitive.longOrNull },
            deliveryFee = changes.read("deliveryFee", received.extras.deliveryFee) { it.jsonPrimitive.longOrNull },
            spotId = changes.read("eatenAtPlaceId", received.extras.spotId) { it.jsonPrimitive.contentOrNull }
        )
    )
}

/** Un champ présent et nul a été effacé ; un champ absent n'a pas changé. */
private fun <T> JsonObject.read(name: String, received: T?, convert: (JsonElement) -> T?): T? =
    get(name).let { if (it == null) received else convert(it) }

fun MealDetails.peopleWith(context: MealContext): List<MealPerson> {
    val shares = context.pending.filter { it.kind == EntryKind.FILL_SHARE }.associateBy { it.subjectId }
    val received = participants.map { person ->
        val dishes = eaters.filter { it.userId == person.userId }.map {
            DishChoicePayload(it.menuItemId, it.sizeLabel, it.price)
        }
        MealPerson(person.userId, person.name, person.hasRated, person.filledById, context.named(dishes))
    }
    return received.withPresence(context).map { person ->
        shares[person.id]?.let { person.withShare(it, context) } ?: person
    }
}

private fun List<MealPerson>.withPresence(context: MealContext): List<MealPerson> {
    val wasPresent = any { it.id == context.selfId }
    val isPresent = context.pending.presenceOr(wasPresent)
    return when {
        isPresent == wasPresent -> this
        isPresent -> this + MealPerson(context.selfId, context.memberNames[context.selfId].orEmpty())
        else -> filter { it.id != context.selfId }
    }
}

/** Ma présence au repas, d'après ce qui attend, sinon celle que le serveur connaît. */
fun List<OutboxEntity>.presenceOr(received: Boolean): Boolean = when {
    any { it.kind == EntryKind.LEAVE_MEAL } -> false
    any { it.kind == EntryKind.JOIN_MEAL } -> true
    else -> received
}

private fun MealPerson.withShare(entry: OutboxEntity, context: MealContext): MealPerson {
    val dishes = context.named(BeefJson.decodeFromString<SharePayload>(entry.body).dishes)
    return copy(filledById = context.selfId.takeIf { dishes.isNotEmpty() }, dishes = dishes, isSharePending = true)
}

/** Dans l'ordre de la carte. Un plat que la carte n'a pas encore reçu attend la page suivante. */
private fun MealContext.named(dishes: List<DishChoicePayload>): List<MealDish> = dishNames.mapNotNull { (id, name) ->
    dishes.find { it.menuItemId == id }?.let { MealDish(id, name, it.sizeLabel, it.price) }
}

package mg.beef.app.core.sync

import mg.beef.app.core.data.api.MealPayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.MealAliasEntity
import mg.beef.app.core.data.database.RefusalEntity
import mg.beef.app.core.domain.EntryKind

/** À appeler dans une transaction, comme tout ce fichier : la page du repas ne doit voir aucun état intermédiaire. */
suspend fun BeefDatabase.receiveMeal(meal: MealPayload) {
    meals().replace(meal.toRows())
    alignRating(meal.id)
    // Ma note est ouverte à tous : un brouillon de correction ne pourrait plus partir.
    if (meal.isRevealed && syncState().current()?.userId in meal.ratedUserIds) ratingDrafts.remove(meal.id)
}

/**
 * Réponse à une demande faite pour [askedId]. Si le serveur a réuni ce repas à un autre, tout ce qui le
 * désignait suit : file, photos en attente, révélation déjà vue et page ouverte.
 */
suspend fun BeefDatabase.receiveAnswer(askedId: String, meal: MealPayload) {
    if (meal.id != askedId) {
        meals().delete(askedId)
        outbox().replaceId(askedId, meal.id)
        duplicates().moveSeenReveal(askedId, meal.id)
        ratingDrafts.move(askedId, meal.id)
        duplicates().saveMealAlias(MealAliasEntity(askedId, meal.id))
    }
    receiveMeal(meal)
}

/** Le repas n'existe plus chez le serveur. Une saisie en attente se perd avec lui : la personne doit le savoir. */
suspend fun BeefDatabase.forgetMeal(mealId: String) {
    val lost = outbox().dependents(mealId).firstOrNull { it.kind != EntryKind.DELETE_MEAL }
    if (lost != null) {
        syncState().addRefusal(RefusalEntity(lost.kind, meals().placeNameOf(mealId).orEmpty(), MEAL_NOT_FOUND))
    }
    outbox().removeDependents(mealId)
    meals().delete(mealId)
}

const val MEAL_NOT_FOUND = "meal_not_found"

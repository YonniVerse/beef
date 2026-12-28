package mg.beef.app.core.sync

import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.domain.OutingKinds

/** Rend le nom à donner à la personne. Un changement de repas s'efface seul : il n'était que dans la file. */
suspend fun BeefDatabase.withdraw(entry: OutboxEntity): String = when {
    entry.kind == EntryKind.ADD_PLACE -> withdrawPlace(entry.subjectId)

    entry.kind == EntryKind.ADD_FAVORITE || entry.kind == EntryKind.REMOVE_FAVORITE ->
        places().nameOf(entry.subjectId)

    entry.kind == EntryKind.ADD_DISH -> withdrawDish(entry.subjectId)

    entry.kind == EntryKind.CORRECT_DISH -> withdrawDishCorrection(entry.subjectId)

    entry.kind == EntryKind.RECORD_MEAL -> withdrawMeal(entry.subjectId)

    entry.kind == EntryKind.DELETE_MEAL -> meals().placeNameOf(entry.subjectId).also {
        forgetUnknownMeal(entry.subjectId)
    }

    entry.kind == EntryKind.START_ORDER -> withdrawOrder(entry.subjectId)

    entry.kind in OutingKinds -> withdrawOuting(entry)

    else -> placeNameOfParent(entry)
}.orEmpty()

private suspend fun BeefDatabase.withdrawPlace(id: String): String? = places().nameOf(id).also {
    places().delete(id)
}

private suspend fun BeefDatabase.withdrawDish(id: String): String? = menu().dish(id)?.name.also {
    menu().delete(id)
}

// La carte garde la correction jusqu'à la prochaine réception complète : on relit donc tout.
private suspend fun BeefDatabase.withdrawDishCorrection(id: String): String? = menu().dish(id)?.name.also {
    syncState().saveCursor(null)
}

private suspend fun BeefDatabase.withdrawMeal(id: String): String? = meals().placeNameOf(id).also {
    outbox().removeDependents(id)
    meals().delete(id)
}

private suspend fun BeefDatabase.withdrawOrder(orderId: String): String? =
    orders.placeNameOf(orderId).also { forgetOrder(orderId) }

/** Un changement dépend d'un repas ou d'une commande. */
private suspend fun BeefDatabase.placeNameOfParent(entry: OutboxEntity): String? =
    entry.parentId?.let { meals().placeNameOf(it) ?: orders.placeNameOf(it) }

/** Jamais reçu sous ce nom, et son ouverture n'est plus dans la file : cette copie resterait seule pour toujours. */
private suspend fun BeefDatabase.forgetUnknownMeal(mealId: String) {
    if (mealPages().details(mealId)?.meal?.revealsAt == null) meals().delete(mealId)
}

/** La suite de la file, le brouillon et les repas prennent l'identifiant du serveur. */
suspend fun BeefDatabase.useExisting(entry: OutboxEntity, existingId: String) {
    val oldId = entry.subjectId
    outbox().replaceId(oldId, existingId)
    mealDrafts().replaceId(oldId, existingId)
    if (entry.kind == EntryKind.ADD_PLACE) {
        duplicates().moveMenu(oldId, existingId)
        duplicates().moveToPlace(oldId, existingId)
        orders.moveToPlace(oldId, existingId)
    } else {
        duplicates().changeEatenDish(oldId, existingId)
        ratingDrafts.replaceId(oldId, existingId)
    }
}

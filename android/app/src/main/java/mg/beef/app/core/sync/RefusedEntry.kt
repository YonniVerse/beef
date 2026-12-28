package mg.beef.app.core.sync

import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.domain.EntryKind

/** Rend le nom à donner à la personne. Un changement de repas s'efface seul : il n'était que dans la file. */
suspend fun BeefDatabase.withdraw(entry: OutboxEntity): String = when (entry.kind) {
    EntryKind.ADD_PLACE -> places().nameOf(entry.subjectId).also {
        places().delete(entry.subjectId)
    }

    EntryKind.ADD_FAVORITE, EntryKind.REMOVE_FAVORITE -> places().nameOf(entry.subjectId)

    EntryKind.ADD_DISH -> menu().dish(entry.subjectId)?.name.also {
        menu().delete(entry.subjectId)
    }

    // La carte garde la correction jusqu'à la prochaine réception complète : on relit donc tout.
    EntryKind.CORRECT_DISH -> menu().dish(entry.subjectId)?.name.also { syncState().saveCursor(null) }

    EntryKind.RECORD_MEAL -> meals().placeNameOf(entry.subjectId).also {
        outbox().removeDependents(entry.subjectId)
        meals().delete(entry.subjectId)
    }

    EntryKind.DELETE_MEAL -> meals().placeNameOf(entry.subjectId).also { forgetUnknownMeal(entry.subjectId) }

    EntryKind.START_ORDER -> withdrawOrder(entry.subjectId)

    else -> placeNameOfParent(entry)
}.orEmpty()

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

package mg.beef.app.core.sync

import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.domain.EntryFamily
import mg.beef.app.core.domain.EntryKind

/** Rend le nom à donner à la personne, vide s'il n'y en a pas. */
suspend fun BeefDatabase.withdraw(entry: OutboxEntity): String = when (entry.kind.family) {
    EntryFamily.PLACE -> withdrawFromPlace(entry)

    EntryFamily.MEAL -> withdrawFromMeal(entry)

    EntryFamily.PHOTO -> entry.parentId?.let { meals().placeNameOf(it) }

    EntryFamily.ORDER -> withdrawFromOrder(entry)

    EntryFamily.OUTING -> withdrawOuting(entry)

    EntryFamily.GOAL -> {
        // Un objectif refusé emporte ce qui le changeait. Il n'a pas de nom à citer.
        if (entry.kind == EntryKind.ADD_GOAL) outbox().removeDependents(entry.subjectId)
        null
    }

    EntryFamily.PROFILE -> null
}.orEmpty()

private suspend fun BeefDatabase.withdrawFromPlace(entry: OutboxEntity): String? = when (entry.kind) {
    EntryKind.ADD_PLACE -> withdrawPlace(entry.subjectId)
    EntryKind.CORRECT_PLACE, EntryKind.ADD_FAVORITE, EntryKind.REMOVE_FAVORITE -> places().nameOf(entry.subjectId)
    EntryKind.ADD_DISH -> withdrawDish(entry.subjectId)
    EntryKind.CORRECT_DISH -> withdrawDishCorrection(entry.subjectId)
    else -> error("Pas une saisie de lieu : ${entry.kind}")
}

/** Un changement de repas s'efface seul : il n'était que dans la file. */
private suspend fun BeefDatabase.withdrawFromMeal(entry: OutboxEntity): String? = when (entry.kind) {
    EntryKind.RECORD_MEAL -> withdrawMeal(entry.subjectId)
    EntryKind.DELETE_MEAL -> meals().placeNameOf(entry.subjectId).also { forgetUnknownMeal(entry.subjectId) }
    else -> entry.parentId?.let { meals().placeNameOf(it) }
}

private suspend fun BeefDatabase.withdrawFromOrder(entry: OutboxEntity): String? =
    orders.placeNameOf(entry.subjectId).also { if (entry.kind == EntryKind.START_ORDER) forgetOrder(entry.subjectId) }

/** Sa correction part avec lui : seule, elle viserait un lieu que le serveur n'a pas, ou celui de quelqu'un d'autre. */
private suspend fun BeefDatabase.withdrawPlace(id: String): String? = places().nameOf(id).also {
    places().delete(id)
    outbox().removeEntry(EntryKind.CORRECT_PLACE, id, id)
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

package mg.beef.app.core.sync

import androidx.room.withTransaction
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.SyncPayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.RefusalEntity
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.database.requeue
import mg.beef.app.core.domain.EntryFamily
import mg.beef.app.core.domain.EntryKind

/** Leurs saisies ne vivent que dans la file, posées sur ce que le serveur a donné : la dernière dit tout. */
private val OverlaidFamilies = setOf(EntryFamily.OUTING, EntryFamily.GOAL, EntryFamily.PROFILE)

/** Leur parent est un repas. */
private val MealFamilies = setOf(EntryFamily.MEAL, EntryFamily.PHOTO)

/** Écritures de la synchronisation. Chacune est entière ou n'a pas lieu. */
class SyncStore(private val database: BeefDatabase) {
    private val state = database.syncState()
    private val outbox = database.outbox()

    suspend fun state(): SyncStateEntity? = state.current()

    suspend fun pauseUntil(until: Long) = state.pauseUntil(until)

    suspend fun forgetCursor() = state.saveCursor(null)

    /**
     * La page et son curseur sont gardés ensemble : une coupure fait reprendre à la page suivante, sans trou.
     * Rend `false`, sans rien écrire, si le compte ou le curseur a changé depuis la demande.
     */
    suspend fun apply(page: SyncPayload, asked: SyncStateEntity): Boolean = database.withTransaction {
        val current = state.current()
        if (current?.userId != asked.userId || current.cursor != asked.cursor) return@withTransaction false
        // Un premier passage renvoie tout mais n'annonce aucune suppression : il part donc d'une base vide.
        if (page.reset || asked.cursor == null) {
            outbox.removeOutside(page.crew?.id)
            database.mealDrafts().removeOutside(page.crew?.id)
            database.clearReceived()
        }
        save(page)
        state.saveCursor(page.nextCursor)
        true
    }

    private suspend fun save(page: SyncPayload) {
        database.crews().replace(page.crew?.toRows())
        database.places().savePlaces(page.places.map { it.toRow() })
        database.menu().save(page.menuItems.map { it.toRow() })
        page.meals.forEach { database.receiveMeal(it) }
        page.outings.forEach { database.plans().replaceOuting(it.toRow(), it.toAnswerRows()) }
        database.goals.replaceGoals(page.goals.map { it.toRow() })
        database.places().replaceFavorites(page.favorites.flatMap { it.toRows() })
        database.tastes.replaceAnswers(page.tastes.flatMap { it.toRows() })
        database.meals().deletePhotos(page.deletions.photoIds)
        page.deletions.mealIds.forEach { database.forgetMeal(it) }
        database.plans().cancelOutings(page.deletions.outingIds)
        database.orders.save(page.orders.map { it.toRow() })
        page.deletions.orderIds.forEach { database.forgetOrder(it) }
        database.notifications.save(page.notifications.map { it.toRow() })
        database.notifications.deleteAbout(page.deletions.mealIds)
    }

    /** Première saisie de la bande du moment, au-delà de [after]. */
    suspend fun nextEntry(after: Long = 0): OutboxEntity? = outbox.next(after)

    suspend fun saveProgress(entry: OutboxEntity, progress: PhotoProgress) =
        outbox.rewrite(entry.position, BeefJson.encodeToString(progress))

    suspend fun onSent(entry: OutboxEntity, received: Received) = database.withTransaction {
        val isStillWanted = outbox.remove(entry.position) > 0
        ReceivedApplier(database).apply(entry, received)
        // Retirée pendant son envoi : le serveur l'a quand même reçue, il faut lui dire de l'oublier.
        if (!isStillWanted && received is Received.Photo && database.meals().count(received.mealId) > 0) {
            database.requeue(EntryKind.DELETE_PHOTO, received.photo.id, body = "", received.mealId)
        }
    }

    /**
     * Retire la saisie et ce qu'elle avait ajouté à l'écran, et garde de quoi prévenir la personne. Si le serveur avait
     * déjà ce lieu ou ce plat, la suite de la file l'utilise : un repas ne se perd pas pour un doublon.
     */
    suspend fun onRefused(entry: OutboxEntity, refusal: ApiResult.Refused) = database.withTransaction {
        val isStillWanted = outbox.remove(entry.position) > 0
        // Annulée ou changée pendant son envoi : la suite de la file dira ce qu'il en est.
        val isUnseen = entry.kind.family in OverlaidFamilies || entry.kind == EntryKind.ADD_PHOTO
        if (!isStillWanted && isUnseen) return@withTransaction
        val label = database.withdraw(entry)
        val isAddition = entry.kind == EntryKind.ADD_PLACE || entry.kind == EntryKind.ADD_DISH
        if (isAddition && refusal.existingId != null) database.useExisting(entry, refusal.existingId)
        val isMerged = entry.kind == EntryKind.ADD_DISH && refusal.existingId != null
        if (!isMerged) database.syncState().addRefusal(RefusalEntity(entry.kind, label, refusal.code))
        val mealId = entry.parentId?.takeIf { entry.kind.family in MealFamilies } ?: return@withTransaction
        // Un seul avis suffit pour tout ce qui attendait un repas disparu.
        if (refusal.code == MEAL_NOT_FOUND) database.outbox().removeDependents(mealId)
        if (refusal.code == MEAL_NOT_FOUND) database.meals().delete(mealId) else database.alignRating(mealId)
    }
}

/** Efface ce qui vient du serveur. Les saisies en attente restent. */
suspend fun BeefDatabase.clearReceived() {
    crews().clear()
    places().clearReceived()
    menu().clearReceived()
    places().clearFavorites()
    tastes.clearAnswers()
    meals().clearReceived()
    plans().clearOutings()
    goals.clearGoals()
    orders.clearReceived()
    notifications.clear()
}

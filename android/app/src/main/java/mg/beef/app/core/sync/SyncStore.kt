package mg.beef.app.core.sync

import androidx.room.withTransaction
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.SyncPayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.FavoriteEntity
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.RefusalEntity
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.domain.EntryKind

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
        database.plans().replaceGoals(page.goals.map { it.toRow() })
        database.places().replaceFavorites(page.favorites.flatMap { it.toRows() })
        database.meals().deletePhotos(page.deletions.photoIds)
        page.deletions.mealIds.forEach { database.forgetMeal(it) }
        database.plans().deleteOutings(page.deletions.outingIds)
        database.orders.save(page.orders.map { it.toRow() })
        page.deletions.orderIds.forEach { database.forgetOrder(it) }
    }

    /** Première saisie de la bande du moment, au-delà de [after]. */
    suspend fun nextEntry(after: Long = 0): OutboxEntity? = outbox.next(after)

    suspend fun saveProgress(entry: OutboxEntity, progress: PhotoProgress) =
        outbox.rewrite(entry.position, BeefJson.encodeToString(progress))

    suspend fun onSent(entry: OutboxEntity, received: Received) = database.withTransaction {
        outbox.remove(entry.position)
        when (received) {
            is Received.Place -> database.places().savePlaces(listOf(received.place.toRow()))

            is Received.Favorite -> state.current()?.let {
                val favorite = FavoriteEntity(it.userId, received.placeId)
                val places = database.places()
                if (received.isFavorite) places.insertFavorites(listOf(favorite)) else places.removeFavorite(favorite)
            }

            is Received.Dishes -> database.menu().save(received.dishes.map { it.toRow() })

            is Received.Meal -> {
                database.receiveAnswer(entry.parentId ?: entry.subjectId, received.meal)
                database.closeOrderOf(entry, received.meal)
            }

            is Received.Order -> database.receiveOrder(entry.subjectId, received.order)

            is Received.OrderGone -> database.forgetOrder(received.orderId)

            is Received.MealDeleted -> database.meals().delete(received.mealId)

            // Un changement de bande pendant l'envoi a pu retirer le repas.
            is Received.Photo -> if (database.meals().count(received.mealId) > 0) {
                database.meals().savePhoto(received.photo.toRow(received.mealId))
            }
        }
    }

    /**
     * Retire la saisie et ce qu'elle avait ajouté à l'écran, et garde de quoi prévenir la personne. Si le serveur avait
     * déjà ce lieu ou ce plat, la suite de la file l'utilise : un repas ne se perd pas pour un doublon.
     */
    suspend fun onRefused(entry: OutboxEntity, refusal: ApiResult.Refused) = database.withTransaction {
        outbox.remove(entry.position)
        val label = database.withdraw(entry)
        val isAddition = entry.kind == EntryKind.ADD_PLACE || entry.kind == EntryKind.ADD_DISH
        if (isAddition && refusal.existingId != null) database.useExisting(entry, refusal.existingId)
        val isMerged = entry.kind == EntryKind.ADD_DISH && refusal.existingId != null
        if (!isMerged) database.syncState().addRefusal(RefusalEntity(entry.kind, label, refusal.code))
        val mealId = entry.parentId ?: return@withTransaction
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
    meals().clearReceived()
    plans().clearOutings()
    plans().clearGoals()
    orders.clearReceived()
}

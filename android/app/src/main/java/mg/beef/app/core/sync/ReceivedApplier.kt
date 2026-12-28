package mg.beef.app.core.sync

import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.FavoriteEntity
import mg.beef.app.core.data.database.OutboxEntity

/** Applique la réponse d'une saisie sans mélanger les écritures avec la synchronisation. */
internal class ReceivedApplier(private val database: BeefDatabase) {
    suspend fun apply(entry: OutboxEntity, received: Received) {
        when (received) {
            is Received.Place, is Received.Favorite, is Received.Dishes -> applyPlace(received)
            is Received.Meal, is Received.MealDeleted -> applyMeal(entry, received)
            is Received.Order, is Received.OrderGone -> applyOrder(entry, received)
            is Received.Photo, is Received.PhotoDeleted -> applyPhoto(received)
            is Received.Outing, is Received.OutingDeleted -> applyOuting(received)
            is PersonalAnswer -> database.receivePersonal(received)
        }
    }

    private suspend fun applyPlace(received: Received) {
        when (received) {
            is Received.Place -> database.places().savePlaces(listOf(received.place.toRow()))

            is Received.Favorite -> database.syncState().current()?.let {
                val favorite = FavoriteEntity(it.userId, received.placeId)
                val places = database.places()
                if (received.isFavorite) places.insertFavorites(listOf(favorite)) else places.removeFavorite(favorite)
            }

            is Received.Dishes -> database.menu().save(received.dishes.map { it.toRow() })

            else -> error("Réponse de lieu inattendue")
        }
    }

    private suspend fun applyMeal(entry: OutboxEntity, received: Received) {
        when (received) {
            is Received.Meal -> {
                database.receiveAnswer(entry.parentId ?: entry.subjectId, received.meal)
                database.closeOrderOf(entry, received.meal)
            }

            is Received.MealDeleted -> database.meals().delete(received.mealId)

            else -> error("Réponse de repas inattendue")
        }
    }

    private suspend fun applyOrder(entry: OutboxEntity, received: Received) {
        when (received) {
            is Received.Order -> database.receiveOrder(entry.subjectId, received.order)
            is Received.OrderGone -> database.forgetOrder(received.orderId)
            else -> error("Réponse de commande inattendue")
        }
    }

    private suspend fun applyPhoto(received: Received) {
        if (received is Received.PhotoDeleted) database.meals().deletePhotos(listOf(received.photoId))
        // Un changement de bande pendant l'envoi a pu retirer le repas.
        if (received is Received.Photo && database.meals().count(received.mealId) > 0) {
            database.meals().savePhoto(received.photo.toRow(received.mealId))
        }
    }

    private suspend fun applyOuting(received: Received) {
        when (received) {
            is Received.Outing -> database.plans().replaceOuting(
                received.outing.toRow(),
                received.outing.toAnswerRows()
            )

            is Received.OutingDeleted -> database.plans().cancelOutings(listOf(received.outingId))

            else -> error("Réponse de sortie inattendue")
        }
    }
}

package mg.beef.app.core.sync

import kotlinx.serialization.Serializable
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.EntryApi
import mg.beef.app.core.data.api.MealPayload
import mg.beef.app.core.data.api.MenuItemPayload
import mg.beef.app.core.data.api.OrderPayload
import mg.beef.app.core.data.api.OutingPayload
import mg.beef.app.core.data.api.PhotoPayload
import mg.beef.app.core.data.api.PlacePayload
import mg.beef.app.core.data.api.UploadReceipt
import mg.beef.app.core.data.api.UploadTicket
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.data.photo.PhotoUploader
import mg.beef.app.core.data.photo.UPLOAD_REFUSED
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.domain.OutingKinds
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.place.domain.Place

private const val PHOTO_NOT_FOUND = "photo_not_found"

/** Ce que le serveur a gardé d'une saisie : sa version remplace celle du téléphone. */
sealed interface Received {
    data class Place(val place: PlacePayload) : Received

    data class Dishes(val dishes: List<MenuItemPayload>) : Received

    data class Meal(val meal: MealPayload) : Received

    data class Favorite(val placeId: String, val isFavorite: Boolean) : Received

    data class MealDeleted(val mealId: String) : Received

    data class Order(val order: OrderPayload) : Received

    data class OrderGone(val orderId: String) : Received

    data class Photo(val mealId: String, val photo: PhotoPayload) : Received

    data class Outing(val outing: OutingPayload) : Received

    data class OutingDeleted(val outingId: String) : Received

    data class PhotoDeleted(val photoId: String) : Received
}

/** Où en est l'envoi d'une photo. Gardé dans la file : après une coupure, on reprend à l'étape suivante. */
@Serializable
data class PhotoProgress(val ticket: UploadTicket? = null, val receipt: UploadReceipt? = null)

/** Envoie une saisie, chacune à son adresse. */
class EntrySender(
    private val api: EntryApi,
    private val uploader: PhotoUploader,
    private val files: PhotoFiles,
    private val saveProgress: suspend (OutboxEntity, PhotoProgress) -> Unit
) {
    suspend fun send(entry: OutboxEntity): ApiResult<Received> = when {
        entry.kind.isOrder() -> api.orders.send(entry)
        entry.kind in OutingKinds -> api.outings.send(entry)
        else -> sendCommon(entry)
    }

    private suspend fun sendCommon(entry: OutboxEntity): ApiResult<Received> = when {
        entry.kind.isMeal() -> sendMeal(entry)
        else -> sendPlace(entry)
    }

    private suspend fun sendPlace(entry: OutboxEntity): ApiResult<Received> = when (entry.kind) {
        EntryKind.ADD_PLACE -> api.addPlace(entry.body).map(Received::Place)

        EntryKind.ADD_FAVORITE, EntryKind.REMOVE_FAVORITE -> {
            val isFavorite = entry.kind == EntryKind.ADD_FAVORITE
            api.setFavorite(entry.subjectId, isFavorite).map { Received.Favorite(entry.subjectId, isFavorite) }
        }

        EntryKind.ADD_DISH -> api.addDish(entry.parent(), entry.body).map(Received::Dishes)

        EntryKind.CORRECT_DISH ->
            api.correctDish(entry.subjectId, entry.body).map { Received.Dishes(listOf(it)) }

        EntryKind.ADD_PHOTO -> sendPhoto(entry)

        EntryKind.DELETE_PHOTO -> deletePhoto(entry)

        else -> error("Saisie inconnue : ${entry.kind}")
    }

    private suspend fun sendMeal(entry: OutboxEntity): ApiResult<Received> = when (entry.kind) {
        EntryKind.RECORD_MEAL -> api.meals.record(entry.body).map(Received::Meal)
        EntryKind.JOIN_MEAL -> api.meals.setPresence(entry.parent(), isPresent = true).map(Received::Meal)
        EntryKind.LEAVE_MEAL -> api.meals.setPresence(entry.parent(), isPresent = false).map(Received::Meal)
        EntryKind.FILL_SHARE -> api.meals.fillShare(entry.parent(), entry.body).map(Received::Meal)
        EntryKind.CORRECT_MEAL -> api.meals.correct(entry.parent(), entry.body).map(Received::Meal)
        EntryKind.RATE_MEAL -> api.meals.rate(entry.parent(), entry.body).map(Received::Meal)
        EntryKind.DELETE_MEAL -> deleteMeal(entry.parent())
        else -> error("Saisie inconnue : ${entry.kind}")
    }

    private suspend fun deletePhoto(entry: OutboxEntity): ApiResult<Received> {
        val result = api.deletePhoto(entry.subjectId)
        return if (result is ApiResult.Refused && result.code == PHOTO_NOT_FOUND) {
            ApiResult.Success(Received.PhotoDeleted(entry.subjectId))
        } else {
            result.map { Received.PhotoDeleted(entry.subjectId) }
        }
    }

    /** Un repas supprimé avant d'avoir été envoyé est inconnu du serveur : il n'y a plus rien à faire. */
    private suspend fun deleteMeal(mealId: String): ApiResult<Received> {
        val result = api.meals.delete(mealId)
        val isUnknown = result is ApiResult.Refused && result.code == MEAL_NOT_FOUND
        val deleted = Received.MealDeleted(mealId)
        return if (isUnknown) ApiResult.Success(deleted) else result.map { deleted }
    }

    private suspend fun sendPhoto(entry: OutboxEntity): ApiResult<Received> {
        val mealId = entry.parent()
        val progress = BeefJson.decodeFromString<PhotoProgress>(entry.body)
        val receipt = progress.receipt?.let { ApiResult.Success(it) } ?: upload(entry, progress.ticket)
        return receipt.then { api.declarePhoto(mealId, it) }.map { Received.Photo(mealId, it) }
    }

    /** Une autorisation gardée est réutilisée : la photo peut être arrivée sans que la réponse nous parvienne. */
    private suspend fun upload(entry: OutboxEntity, kept: UploadTicket?): ApiResult<UploadReceipt> {
        val file = files.fileOf(entry.subjectId)
        if (!file.exists()) return ApiResult.Refused(UPLOAD_REFUSED)
        val first = kept?.let { uploader.upload(it, file) }
        // Refusée avec une autorisation gardée, elle a sans doute expiré : une neuve tranche.
        val result = if (first == null || first is ApiResult.Refused) {
            api.authorizePhoto(entry.parent()).then { ticket ->
                saveProgress(entry, PhotoProgress(ticket = ticket))
                uploader.upload(ticket, file)
            }
        } else {
            first
        }
        if (result is ApiResult.Success) saveProgress(entry, PhotoProgress(receipt = result.value))
        return result
    }
}

private fun OutboxEntity.parent(): String = checkNotNull(parentId) { "Saisie sans parent : $kind" }

inline fun <T, R> ApiResult<T>.map(change: (T) -> R): ApiResult<R> = then { ApiResult.Success(change(it)) }

inline fun <T, R> ApiResult<T>.then(next: (T) -> ApiResult<R>): ApiResult<R> = when (this) {
    is ApiResult.Success -> next(value)
    is ApiResult.Refused -> this
    is ApiResult.Unavailable -> this
    ApiResult.Unauthenticated -> ApiResult.Unauthenticated
}

private fun EntryKind.isOrder() = this in setOf(
    EntryKind.START_ORDER,
    EntryKind.STOP_ORDER,
    EntryKind.CORRECT_ORDER,
    EntryKind.ABANDON_ORDER
)

private fun EntryKind.isMeal() = this in setOf(
    EntryKind.RECORD_MEAL,
    EntryKind.JOIN_MEAL,
    EntryKind.LEAVE_MEAL,
    EntryKind.FILL_SHARE,
    EntryKind.CORRECT_MEAL,
    EntryKind.RATE_MEAL,
    EntryKind.DELETE_MEAL
)

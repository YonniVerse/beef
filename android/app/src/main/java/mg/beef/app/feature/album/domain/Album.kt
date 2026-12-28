package mg.beef.app.feature.album.domain

import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow

/** [full], l'original, est une adresse qui expire ; [thumbnail] reste valable. */
data class AlbumPhoto(
    val id: String,
    val mealId: String,
    val placeName: String,
    val eatenAt: LocalDateTime,
    val authorId: String,
    val thumbnail: String,
    val full: String,
    val isMine: Boolean
)

/** Photos d'un même repas, dans l'ordre où elles s'affichent. */
data class MealPhotos(val mealId: String, val placeName: String, val day: LocalDate, val photos: List<AlbumPhoto>)

/** Garde l'ordre reçu : le repas le plus récent d'abord. */
fun List<AlbumPhoto>.byMeal(): List<MealPhotos> = groupBy { it.mealId }.map { (mealId, photos) ->
    MealPhotos(mealId, photos.first().placeName, photos.first().eatenAt.toLocalDate(), photos)
}

interface AlbumRepository {
    fun photos(): Flow<List<AlbumPhoto>>

    /** Demande au serveur des adresses encore valables pour les photos d'un repas. Sans effet hors ligne. */
    suspend fun refresh(mealId: String)

    /** Sans effet sur la photo d'une autre personne. */
    suspend fun delete(photo: AlbumPhoto)
}

/** [SHARED] : le téléphone demande à la personne où ranger la photo, et ne dit pas ce qu'elle a choisi. */
enum class ExportResult { SAVED, SHARED, FAILED }

interface PhotoExporter {
    /** Range la photo dans le téléphone sans la recompresser. */
    suspend fun export(original: ByteArray): ExportResult

    /** Efface la copie laissée par un partage précédent. */
    suspend fun clean()
}

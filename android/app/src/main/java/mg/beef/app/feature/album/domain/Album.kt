package mg.beef.app.feature.album.domain

import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow

/** [full], l'original, est une adresse qui expire ; [thumbnail] reste valable. Avant l'envoi, la copie locale. */
data class AlbumPhoto(
    val id: String,
    val mealId: String,
    val authorId: String,
    val thumbnail: String,
    val full: String,
    val isMine: Boolean,
    val isSent: Boolean = true
)

/**
 * Un repas et ses photos, dans l'ordre où elles s'affichent. [photoRoom] : ce que je peux encore y ajouter.
 * [guestIds] : qui était là.
 */
data class MealPhotos(
    val mealId: String,
    val placeName: String,
    val eatenAt: LocalDateTime,
    val photos: List<AlbumPhoto>,
    val photoRoom: Int = 0,
    val placeId: String = "",
    val guestIds: Set<String> = emptySet()
)

interface AlbumRepository {
    /** Du plus récent au plus ancien, repas sans photo compris. */
    fun meals(): Flow<List<MealPhotos>>

    /** Visibles tout de suite, envoyées dès que possible. */
    suspend fun add(mealId: String, photoIds: List<String>)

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

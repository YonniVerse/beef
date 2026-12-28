package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {
    /**
     * Du plus récent au plus ancien. Un repas dont le lieu n'est pas encore arrivé attend la page suivante,
     * et celui qu'on vient de supprimer ne se montre plus.
     */
    @Transaction
    @Query(
        """
        SELECT meal.*, place.name AS placeName
        FROM meals AS meal INNER JOIN places AS place ON place.id = meal.placeId
        WHERE meal.id NOT IN (SELECT subjectId FROM outbox WHERE kind = 'DELETE_MEAL')
        ORDER BY meal.eatenAt DESC
        """
    )
    fun observeMemories(): Flow<List<MealMemory>>

    /** Le serveur envoie toujours un repas entier : ce qui n'y est plus disparaît avec l'ancien. */
    @Transaction
    suspend fun replace(rows: MealRows) {
        delete(rows.meal.id)
        insert(rows.meal)
        insertContent(rows.participants, rows.eaters, rows.ratings, rows.photos)
    }

    @Query("DELETE FROM meals WHERE id = :id")
    suspend fun delete(id: String)

    @Insert
    suspend fun insert(meal: MealEntity)

    @Insert
    suspend fun insertContent(
        participants: List<MealParticipantEntity>,
        eaters: List<MealDishEaterEntity>,
        ratings: List<RatingEntity>,
        photos: List<PhotoEntity>
    )

    @Query("DELETE FROM photos WHERE id IN (:ids)")
    suspend fun deletePhotos(ids: List<String>)

    /** Un repas qui attend son envoi n'existe que sur ce téléphone : il reste. */
    @Query("DELETE FROM meals WHERE id NOT IN (SELECT subjectId FROM outbox)")
    suspend fun clearReceived()

    @Query("SELECT COUNT(*) FROM meals WHERE id = :id")
    suspend fun count(id: String): Int

    @Upsert
    suspend fun savePhoto(photo: PhotoEntity)

    @Query(
        "SELECT place.name FROM meals AS meal INNER JOIN places AS place ON place.id = meal.placeId WHERE meal.id = :id"
    )
    suspend fun placeNameOf(id: String): String?
}

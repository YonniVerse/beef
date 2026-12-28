package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

/** Ce que la saisie des repas garde sur ce téléphone seulement. */
@Dao
interface MealDraftDao {
    @Query("SELECT * FROM meal_drafts WHERE crewId = :crewId")
    suspend fun draft(crewId: String): MealDraftEntity?

    @Upsert
    suspend fun save(draft: MealDraftEntity)

    /** Un plat ou un lieu en double a pris l'identifiant du serveur. */
    @Query("UPDATE meal_drafts SET body = REPLACE(body, :oldId, :newId)")
    suspend fun replaceId(oldId: String, newId: String)

    /** La photo [id] attend dans la file ou dans un brouillon. */
    @Query(
        """
        SELECT EXISTS(SELECT 1 FROM outbox WHERE subjectId = :id)
            OR EXISTS(SELECT 1 FROM meal_drafts WHERE INSTR(body, :id) > 0)
        """
    )
    suspend fun isPhotoUsed(id: String): Boolean

    @Query("DELETE FROM meal_drafts")
    suspend fun clear()

    @Query("DELETE FROM meal_drafts WHERE crewId IS NOT :crewId")
    suspend fun removeOutside(crewId: String?)

    @Query("SELECT COUNT(*) > 0 FROM seen_reveals WHERE mealId = :mealId")
    suspend fun isRevealSeen(mealId: String): Boolean

    @Upsert
    suspend fun saveSeenReveal(reveal: SeenRevealEntity)

    @Query("DELETE FROM seen_reveals")
    suspend fun clearSeenReveals()
}

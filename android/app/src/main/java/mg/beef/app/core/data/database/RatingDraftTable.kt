package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert

/** Note commencée puis fermée avant d'être enregistrée. Pas de clé étrangère : recevoir un repas le réécrit. */
@Entity(tableName = "rating_drafts")
data class RatingDraftEntity(@PrimaryKey val mealId: String, val body: String)

@Dao
interface RatingDraftDao {
    @Query("SELECT body FROM rating_drafts WHERE mealId = :mealId")
    suspend fun body(mealId: String): String?

    @Upsert
    suspend fun save(draft: RatingDraftEntity)

    @Query("DELETE FROM rating_drafts WHERE mealId = :mealId")
    suspend fun remove(mealId: String)

    /** Le repas a pris l'identifiant du serveur. */
    @Query("UPDATE OR REPLACE rating_drafts SET mealId = :newId WHERE mealId = :oldId")
    suspend fun move(oldId: String, newId: String)

    /** Un plat en double a pris l'identifiant du serveur. */
    @Query("UPDATE rating_drafts SET body = REPLACE(body, :oldId, :newId)")
    suspend fun replaceId(oldId: String, newId: String)

    /** La note d'un repas supprimé ne se finira plus : elle ne retient personne. */
    @Query("SELECT COUNT(*) FROM rating_drafts WHERE mealId IN (SELECT id FROM meals)")
    suspend fun count(): Int

    @Query("DELETE FROM rating_drafts")
    suspend fun clear()
}

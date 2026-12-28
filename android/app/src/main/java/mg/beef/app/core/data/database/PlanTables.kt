package mg.beef.app.core.data.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert

/**
 * Sortie prévue. [mealId] est le repas qui l'a close. Annulée, elle reste avec [isCancelled] pour que ses notifications
 * disent encore de quoi elles parlent.
 */
@Entity(tableName = "outings")
data class OutingEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val plannedAt: Long,
    val placeId: String?,
    val mealId: String?,
    @ColumnInfo(defaultValue = "0") val isCancelled: Boolean = false
)

@Entity(
    tableName = "outing_answers",
    primaryKeys = ["outingId", "userId"],
    foreignKeys = [
        ForeignKey(OutingEntity::class, ["id"], ["outingId"], onDelete = ForeignKey.CASCADE)
    ]
)
data class OutingAnswerEntity(val outingId: String, val userId: String, val answer: String)

class OutingMemory(
    @Embedded val outing: OutingEntity,
    @Relation(parentColumn = "id", entityColumn = "outingId")
    val answers: List<OutingAnswerEntity>
)

/** Objectif actif, avec l'avancée calculée par le serveur. */
@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val type: String,
    val period: String?,
    val isWholeCrewRequired: Boolean,
    val placeId: String?,
    val count: Int,
    val total: Int,
    val isAchieved: Boolean,
    val periodEndsAt: Long?
)

/** Sorties prévues. */
@Dao
interface PlanDao {
    @Transaction
    @Query("SELECT * FROM outings WHERE mealId IS NULL AND isCancelled = 0")
    suspend fun openOutings(): List<OutingMemory>

    @Query("SELECT * FROM outings WHERE id = :id")
    suspend fun outing(id: String): OutingEntity?

    @Transaction
    suspend fun replaceOuting(outing: OutingEntity, answers: List<OutingAnswerEntity>) {
        saveOuting(outing)
        deleteAnswers(listOf(outing.id))
        insertAnswers(answers)
    }

    @Upsert
    suspend fun saveOuting(outing: OutingEntity)

    @Insert
    suspend fun insertAnswers(answers: List<OutingAnswerEntity>)

    @Transaction
    suspend fun cancelOutings(ids: List<String>) {
        markCancelled(ids)
        deleteAnswers(ids)
    }

    @Query("UPDATE outings SET isCancelled = 1 WHERE id IN (:ids)")
    suspend fun markCancelled(ids: List<String>)

    @Query("DELETE FROM outing_answers WHERE outingId IN (:ids)")
    suspend fun deleteAnswers(ids: List<String>)

    /** Plus aucune notification n'en parle. */
    @Query("DELETE FROM outings WHERE isCancelled = 1 AND id NOT IN (SELECT subjectId FROM notifications)")
    suspend fun forgetCancelledOutings()

    @Query("DELETE FROM outings")
    suspend fun clearOutings()
}

@Dao
interface GoalDao {
    @Transaction
    suspend fun replaceGoals(goals: List<GoalEntity>) {
        clearGoals()
        insertGoals(goals)
    }

    @Insert
    suspend fun insertGoals(goals: List<GoalEntity>)

    @Query("DELETE FROM goals")
    suspend fun clearGoals()

    /** Du plus ancien au plus récent : les identifiants suivent l'ordre de création. */
    @Query("SELECT * FROM goals ORDER BY id")
    suspend fun goals(): List<GoalEntity>

    @Upsert
    suspend fun save(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun delete(id: String)

    /** Prochaine sortie prévue dont le repas n'est pas encore enregistré. */
    @Query("SELECT MIN(plannedAt) FROM outings WHERE mealId IS NULL AND isCancelled = 0 AND plannedAt >= :now")
    suspend fun nextOutingAt(now: Long): Long?
}

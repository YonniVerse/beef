package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** [type] garde le texte du serveur. [subjectId] est un repas, une sortie, un objectif ou un membre, selon le type. */
@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val type: String,
    val subjectId: String,
    val actorId: String?,
    val occurredAt: Long,
    val isRead: Boolean
)

/**
 * [isSeen] tient compte de ce qui attend l'envoi. [subjectAt] et [placeName] sont l'heure et le lieu du repas ou de la
 * sortie, même annulée, si le téléphone les a.
 * [outingId] est une sortie encore prévue, [mealId] le repas dont on parle ou celui qui a clos la sortie.
 */
data class NotificationRow(
    @Embedded val notification: NotificationEntity,
    val isSeen: Boolean,
    val subjectAt: Long?,
    val placeName: String?,
    val outingId: String?,
    val mealId: String?
)

@Dao
interface NotificationDao {
    /** De la plus récente à la plus ancienne. Les identifiants suivent l'ordre d'arrivée, comme chez le serveur. */
    @Query(
        """
        SELECT item.*, COALESCE(outing.plannedAt, meal.eatenAt) AS subjectAt, place.name AS placeName,
            meal.id AS mealId,
            CASE WHEN outing.mealId IS NULL AND outing.isCancelled = 0 AND outing.id NOT IN (
                SELECT entry.parentId FROM outbox AS entry WHERE entry.kind IN ('DELETE_OUTING', 'LINK_OUTING_MEAL')
            ) THEN outing.id END AS outingId,
            item.isRead OR EXISTS (
                SELECT 1 FROM outbox AS entry
                WHERE (entry.kind = 'READ_NOTIFICATION' AND entry.subjectId = item.id)
                    OR (entry.kind = 'READ_NOTIFICATIONS' AND entry.subjectId >= item.id)
            ) AS isSeen
        FROM notifications AS item
        LEFT JOIN outings AS outing ON outing.id = item.subjectId
        LEFT JOIN meals AS meal ON meal.id = COALESCE(outing.mealId, item.subjectId)
        LEFT JOIN places AS place ON place.id = COALESCE(outing.placeId, meal.placeId)
        WHERE item.occurredAt >= :since
        ORDER BY item.occurredAt DESC, item.id DESC
        """
    )
    fun observe(since: Long): Flow<List<NotificationRow>>

    @Upsert
    suspend fun save(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE id <= :lastId")
    suspend fun markReadUpTo(lastId: String)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM notifications WHERE subjectId IN (:subjectIds)")
    suspend fun deleteAbout(subjectIds: List<String>)

    @Query("DELETE FROM notifications WHERE occurredAt < :time")
    suspend fun deleteBefore(time: Long)

    @Query("DELETE FROM notifications")
    suspend fun clear()
}

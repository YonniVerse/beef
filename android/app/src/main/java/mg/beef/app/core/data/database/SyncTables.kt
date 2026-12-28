package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import mg.beef.app.core.domain.EntryKind

/** Compte dont les données sont sur ce téléphone, et où en est sa synchronisation. Une seule ligne. */
@Entity(tableName = "sync_state")
data class SyncStateEntity(
    val userId: String,
    val cursor: String? = null,
    /** Le serveur a demandé d'attendre jusque-là. */
    val pausedUntil: Long = 0,
    @PrimaryKey val id: Int = 1
)

/**
 * Saisie à envoyer, dans l'ordre de [position]. Elle ne part que si la bande du moment est [crewId].
 * [parentId] est ce dont elle dépend : le lieu d'un plat, ou le repas pour tout ce qui le concerne.
 */
@Entity(tableName = "outbox")
data class OutboxEntity(
    val crewId: String?,
    val kind: EntryKind,
    val subjectId: String,
    val body: String,
    val parentId: String? = null,
    /** Une note à qui il manque un goût attend ici sans partir : le serveur la refuserait. */
    val isReady: Boolean = true,
    @PrimaryKey(autoGenerate = true) val position: Long = 0
)

/** Saisie refusée pour de bon par le serveur, gardée jusqu'à ce que la personne l'ait lu. */
@Entity(tableName = "refusals")
data class RefusalEntity(
    val kind: EntryKind,
    val label: String,
    val code: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)

@Dao
interface SyncStateDao {
    @Query("SELECT * FROM sync_state")
    fun observe(): Flow<SyncStateEntity?>

    @Query("SELECT * FROM sync_state")
    suspend fun current(): SyncStateEntity?

    @Upsert
    suspend fun save(state: SyncStateEntity)

    @Query("UPDATE sync_state SET cursor = :cursor")
    suspend fun saveCursor(cursor: String?)

    @Query("UPDATE sync_state SET pausedUntil = :until")
    suspend fun pauseUntil(until: Long)

    @Query("DELETE FROM sync_state")
    suspend fun clear()

    @Insert
    suspend fun addRefusal(refusal: RefusalEntity)

    @Query("SELECT * FROM refusals ORDER BY id LIMIT 1")
    fun observeFirstRefusal(): Flow<RefusalEntity?>

    @Query("DELETE FROM refusals WHERE id = :id")
    suspend fun removeRefusal(id: Long)

    @Query("DELETE FROM refusals")
    suspend fun clearRefusals()
}

@Dao
interface OutboxDao : OutboxRemovalDao {
    @Insert
    suspend fun add(entry: OutboxEntity)

    /** La plus ancienne saisie de la bande du moment, au-delà de [after]. */
    @Query(
        """
        SELECT * FROM outbox WHERE crewId IS (SELECT id FROM crews) AND position > :after AND isReady = 1
        ORDER BY position LIMIT 1
        """
    )
    suspend fun next(after: Long = 0): OutboxEntity?

    @Query("SELECT * FROM outbox WHERE parentId = :parentId ORDER BY position")
    suspend fun dependents(parentId: String): List<OutboxEntity>

    /** Pour une photo, où en est son envoi : on reprend là après une coupure. */
    @Query("UPDATE outbox SET body = :body, isReady = :isReady WHERE position = :position")
    suspend fun rewrite(position: Long, body: String, isReady: Boolean = true)

    @Query(
        """
        UPDATE outbox SET body = REPLACE(body, :oldId, :newId), parentId = REPLACE(parentId, :oldId, :newId),
            subjectId = REPLACE(subjectId, :oldId, :newId)
        """
    )
    suspend fun replaceId(oldId: String, newId: String)

    @Query("SELECT * FROM outbox WHERE kind IN (:kinds) ORDER BY position")
    suspend fun ofKinds(kinds: Set<EntryKind>): List<OutboxEntity>

    @Query("SELECT COUNT(*) FROM outbox WHERE isReady = :isReady")
    suspend fun count(isReady: Boolean = true): Int
}

/** Ce qui quitte la file : parti, refusé, remplacé ou abandonné. */
interface OutboxRemovalDao {
    /** Le lien entre une sortie et son repas dépend des deux : sans le repas, la sortie redevient prévue. */
    @Query(
        """
        DELETE FROM outbox WHERE parentId = :parentId
            OR (kind = 'LINK_OUTING_MEAL' AND INSTR(body, :parentId) > 0)
        """
    )
    suspend fun removeDependents(parentId: String)

    @Query("DELETE FROM outbox WHERE kind = :kind AND subjectId = :subjectId AND parentId IS :parentId")
    suspend fun removeEntry(kind: EntryKind, subjectId: String, parentId: String?)

    /** Rend 0 si la saisie avait déjà quitté la file, annulée ou remplacée pendant son envoi. */
    @Query("DELETE FROM outbox WHERE position = :position")
    suspend fun remove(position: Long): Int

    @Query("DELETE FROM outbox WHERE crewId IS NOT :crewId")
    suspend fun removeOutside(crewId: String?)
}

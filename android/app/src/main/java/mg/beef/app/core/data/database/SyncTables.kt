package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Compte dont les données sont sur ce téléphone, et où en est sa synchronisation. Une seule ligne. */
@Entity(tableName = "sync_state")
data class SyncStateEntity(
    val userId: String,
    val cursor: String? = null,
    /** Le serveur a demandé d'attendre jusque-là. */
    val pausedUntil: Long = 0,
    @PrimaryKey val id: Int = 1
)

enum class OutboxKind { ADD_PLACE }

/** Saisie à envoyer, dans l'ordre de [position]. Elle ne part que si la bande du moment est [crewId]. */
@Entity(tableName = "outbox")
data class OutboxEntity(
    val crewId: String?,
    val kind: OutboxKind,
    val subjectId: String,
    val body: String,
    @PrimaryKey(autoGenerate = true) val position: Long = 0
)

/** Saisie refusée pour de bon par le serveur, gardée jusqu'à ce que la personne l'ait lu. */
@Entity(tableName = "refusals")
data class RefusalEntity(val label: String, val code: String, @PrimaryKey(autoGenerate = true) val id: Long = 0)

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
}

@Dao
interface OutboxDao {
    @Insert
    suspend fun add(entry: OutboxEntity)

    /** La plus ancienne saisie de la bande du moment. */
    @Query("SELECT * FROM outbox WHERE crewId IS (SELECT id FROM crews) ORDER BY position LIMIT 1")
    suspend fun next(): OutboxEntity?

    @Query("SELECT COUNT(*) FROM outbox")
    suspend fun count(): Int

    @Query("DELETE FROM outbox WHERE position = :position")
    suspend fun remove(position: Long)

    @Query("DELETE FROM outbox WHERE crewId IS NOT :crewId")
    suspend fun removeOutside(crewId: String?)
}

@Dao
interface RefusalDao {
    @Insert
    suspend fun add(refusal: RefusalEntity)

    @Query("SELECT * FROM refusals ORDER BY id LIMIT 1")
    fun observeFirst(): Flow<RefusalEntity?>

    @Query("DELETE FROM refusals WHERE id = :id")
    suspend fun remove(id: Long)

    @Query("DELETE FROM refusals")
    suspend fun clear()
}

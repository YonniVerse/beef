package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import mg.beef.app.core.domain.EntryKind

/** Ce qui attend dans la file, à poser par-dessus ce que le serveur a donné. */
@Dao
interface PendingDao {
    @Query("SELECT * FROM outbox WHERE kind IN (:kinds) ORDER BY position")
    fun observe(kinds: List<EntryKind>): Flow<List<OutboxEntity>>

    @Query("SELECT * FROM outbox WHERE kind IN (:kinds) ORDER BY position")
    suspend fun ofKinds(kinds: List<EntryKind>): List<OutboxEntity>

    /** Lire jusqu'à une notification couvre toutes celles d'avant. */
    @Query(
        """
        DELETE FROM outbox
        WHERE kind IN ('READ_NOTIFICATION', 'READ_NOTIFICATIONS') AND subjectId <= :lastId
        """
    )
    suspend fun removeReadsUpTo(lastId: String)

    /** Le compte n'existe plus : rien de ce qui attend ne pourra partir. */
    @Query("DELETE FROM outbox")
    suspend fun clear()
}

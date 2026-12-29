package mg.beef.app.core.data.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.ForeignKey.Companion.CASCADE
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Une seule ligne : un compte n'a qu'une bande. */
@Entity(tableName = "crews")
data class CrewEntity(
    @PrimaryKey val id: String,
    val name: String,
    val inviteCode: String,
    val isReady: Boolean,
    @ColumnInfo(defaultValue = "") val createdAt: String = "",
    val creatorId: String? = null
)

@Entity(
    tableName = "crew_members",
    primaryKeys = ["crewId", "userId"],
    foreignKeys = [
        ForeignKey(CrewEntity::class, ["id"], ["crewId"], onDelete = ForeignKey.CASCADE)
    ]
)
data class CrewMemberEntity(
    val crewId: String,
    val userId: String,
    val name: String,
    val avatarUrl: String?,
    val rank: Int
)

class CrewWithMembers(
    @Embedded val crew: CrewEntity,
    @Relation(parentColumn = "id", entityColumn = "crewId") val members: List<CrewMemberEntity>
)

@Dao
interface CrewDao {
    @Transaction
    @Query("SELECT * FROM crews LIMIT 1")
    fun observe(): Flow<CrewWithMembers?>

    @Transaction
    @Query("SELECT * FROM crews LIMIT 1")
    suspend fun current(): CrewWithMembers?

    @Query("SELECT id FROM crews LIMIT 1")
    suspend fun currentId(): String?

    @Query("SELECT * FROM crew_members")
    suspend fun members(): List<CrewMemberEntity>

    /** Une bande nulle efface celle du téléphone. */
    @Transaction
    suspend fun replace(crew: CrewWithMembers?) {
        clear()
        if (crew == null) return
        insert(crew.crew)
        insertMembers(crew.members)
    }

    @Query("DELETE FROM crews")
    suspend fun clear()

    @Insert
    suspend fun insert(crew: CrewEntity)

    @Insert
    suspend fun insertMembers(members: List<CrewMemberEntity>)
}

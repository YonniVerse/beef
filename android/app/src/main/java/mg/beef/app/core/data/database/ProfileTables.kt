package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Réglages du compte. Une seule ligne, absente tant que le serveur ne les a pas donnés. */
@Entity(tableName = "profile")
data class ProfileEntity(val mutedTopics: List<String>, @PrimaryKey val id: Int = 1)

/** Mêmes comptes que le serveur, faits ici pour se lire sans réseau. */
data class PersonFiguresRow(val mealCount: Int, val dishCount: Int, val photoCount: Int)

data class CrewFiguresRow(val mealCount: Int, val dishCount: Int, val placeCount: Int, val photoCount: Int)

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile")
    suspend fun current(): ProfileEntity?

    @Upsert
    suspend fun save(profile: ProfileEntity)

    @Query("DELETE FROM profile")
    suspend fun clear()

    @Query("UPDATE crew_members SET name = :name, avatarUrl = :photo WHERE userId = :userId")
    suspend fun updateMember(userId: String, name: String, photo: String?)

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM meal_participants WHERE userId = :userId) AS mealCount,
            (SELECT COUNT(DISTINCT menuItemId) FROM meal_dish_eaters WHERE userId = :userId) AS dishCount,
            (SELECT COUNT(*) FROM photos WHERE authorId = :userId) AS photoCount
        """
    )
    fun observeFigures(userId: String): Flow<PersonFiguresRow>

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM meals) AS mealCount,
            (SELECT COUNT(DISTINCT menuItemId) FROM meal_dish_eaters) AS dishCount,
            (SELECT COUNT(DISTINCT placeId) FROM meals) AS placeCount,
            (SELECT COUNT(*) FROM photos) AS photoCount
        """
    )
    fun observeCrewFigures(): Flow<CrewFiguresRow>
}

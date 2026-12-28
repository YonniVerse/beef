package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MenuDao {
    /** Même règle que le serveur : un plat retiré ne compte plus, sauf si la bande l'a goûté. */
    @Query(
        """
        SELECT item.*, COUNT(eater.userId) > 0 AS isTasted, AVG(eater.taste) AS average
        FROM menu_items AS item LEFT JOIN meal_dish_eaters AS eater ON eater.menuItemId = item.id
        GROUP BY item.id HAVING item.isRetired = 0 OR COUNT(eater.userId) > 0
        ORDER BY item.position, item.name
        """
    )
    fun observe(): Flow<List<MenuItemProgress>>

    @Upsert
    suspend fun save(items: List<MenuItemEntity>)

    /** Même règle que les lieux : un plat qui attend son envoi reste. */
    @Query("DELETE FROM menu_items WHERE id NOT IN (SELECT subjectId FROM outbox)")
    suspend fun clearReceived()

    @Query("SELECT * FROM menu_items WHERE id = :id")
    suspend fun dish(id: String): MenuItemEntity?

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM menu_items WHERE placeId = :placeId")
    suspend fun nextPosition(placeId: String): Int

    @Query("DELETE FROM menu_items WHERE id = :id")
    suspend fun delete(id: String)
}

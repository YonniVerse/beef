package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Query

/** Remplace un lieu ou un plat saisi ici par celui que le serveur avait déjà. */
@Dao
interface DuplicateDao {
    @Query("UPDATE menu_items SET placeId = :newId WHERE placeId = :oldId")
    suspend fun moveMenu(oldId: String, newId: String)

    @Query("UPDATE meals SET placeId = :newId WHERE placeId = :oldId")
    suspend fun moveToPlace(oldId: String, newId: String)

    @Query("UPDATE OR IGNORE meal_dishes SET menuItemId = :newId WHERE menuItemId = :oldId")
    suspend fun changeDish(oldId: String, newId: String)

    @Query("UPDATE OR IGNORE meal_dish_eaters SET menuItemId = :newId WHERE menuItemId = :oldId")
    suspend fun changeEatenDish(oldId: String, newId: String)
}

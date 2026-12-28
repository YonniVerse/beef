package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

/** Remplace un lieu, un plat ou un repas saisi ici par celui que le serveur avait déjà. */
@Dao
interface DuplicateDao {
    @Query("UPDATE menu_items SET placeId = :newId WHERE placeId = :oldId")
    suspend fun moveMenu(oldId: String, newId: String)

    @Query("UPDATE meals SET placeId = :newId WHERE placeId = :oldId")
    suspend fun moveToPlace(oldId: String, newId: String)

    @Query("UPDATE OR IGNORE meal_dish_eaters SET menuItemId = :newId WHERE menuItemId = :oldId")
    suspend fun changeEatenDish(oldId: String, newId: String)

    @Upsert
    suspend fun saveMealAlias(alias: MealAliasEntity)

    @Query("SELECT mealId FROM meal_aliases WHERE id = :id")
    suspend fun mealIdOf(id: String): String?

    /** Une révélation déjà vue ne se rejoue pas sous l'autre identifiant. */
    @Query("UPDATE OR REPLACE seen_reveals SET mealId = :newId WHERE mealId = :oldId")
    suspend fun moveSeenReveal(oldId: String, newId: String)

    @Query("DELETE FROM meal_aliases")
    suspend fun clearMealAliases()
}

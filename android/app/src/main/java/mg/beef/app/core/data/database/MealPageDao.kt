package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction

/** Lectures de la page d'un repas. À faire dans une même transaction. */
@Dao
interface MealPageDao {
    @Transaction
    @Query(
        """
        SELECT meal.*, place.name AS placeName
        FROM meals AS meal INNER JOIN places AS place ON place.id = meal.placeId
        WHERE meal.id = :id
        """
    )
    suspend fun details(id: String): MealDetails?

    /** Dans l'ordre de la carte. Un plat choisi ici peut ne pas être encore dans le repas reçu. */
    @Query("SELECT id, name FROM menu_items WHERE placeId = :placeId ORDER BY position, name")
    suspend fun dishNames(placeId: String): List<DishName>

    @Query("SELECT menuItemId FROM meal_dish_eaters WHERE mealId = :mealId AND userId = :userId")
    suspend fun dishIdsOf(mealId: String, userId: String): List<String>
}

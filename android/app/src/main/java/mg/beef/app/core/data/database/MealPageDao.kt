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
        SELECT meal.*, place.name AS placeName, spot.name AS spotName
        FROM meals AS meal INNER JOIN places AS place ON place.id = meal.placeId
            LEFT JOIN places AS spot ON spot.id = meal.eatenAtPlaceId
        WHERE meal.id = :id
        """
    )
    suspend fun details(id: String): MealDetails?

    @Query(
        """
        SELECT dish.*, item.name
        FROM meal_dishes AS dish INNER JOIN menu_items AS item ON item.id = dish.menuItemId
        WHERE dish.mealId = :mealId ORDER BY item.position, item.name
        """
    )
    suspend fun dishes(mealId: String): List<NamedMealDish>
}

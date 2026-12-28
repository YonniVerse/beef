package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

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

    /** Photos de la bande, celles du repas le plus récent d'abord. */
    @Query(
        """
        SELECT meal.placeId, photo.thumbnailUrl
        FROM photos AS photo INNER JOIN meals AS meal ON meal.id = photo.mealId
        ORDER BY meal.eatenAt DESC, photo.id
        """
    )
    fun observePhotos(): Flow<List<PlacePhoto>>

    /** Attente et frais des repas de la bande, pour dire ce qui est habituel dans chaque lieu. */
    @Query(
        """
        SELECT placeId, waitMinutes, packagingFee, deliveryFee FROM meals
        WHERE waitMinutes IS NOT NULL OR packagingFee IS NOT NULL OR deliveryFee IS NOT NULL
        """
    )
    fun observeExtras(): Flow<List<MealExtrasRow>>
}

data class PlacePhoto(val placeId: String, val thumbnailUrl: String)

data class MealExtrasRow(val placeId: String, val waitMinutes: Int?, val packagingFee: Long?, val deliveryFee: Long?)

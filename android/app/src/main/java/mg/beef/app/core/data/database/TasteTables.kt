package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/** [family] et [answer] gardent le texte du serveur, même inconnu de cette version : la lecture les trie. */
@Entity(tableName = "taste_answers", primaryKeys = ["userId", "family"])
data class TasteAnswerEntity(val userId: String, val family: String, val answer: String)

/** « Pas ce soir ». Un lieu y est une fois par soir. */
@Entity(tableName = "skipped_places", primaryKeys = ["placeId", "hiddenUntil"])
data class SkippedPlaceEntity(val placeId: String, val skippedAt: Long, val hiddenUntil: Long)

/** Plat mangé par une personne. [taste] manque si elle n'a pas noté ou si sa note est secrète. */
data class EatenDishRow(
    val mealId: String,
    val personId: String,
    val dishId: String,
    val placeId: String,
    val eatenAt: Long,
    val taste: Int?,
    val isRevealed: Boolean
)

/** Lectures du moteur de goûts, à faire dans une même transaction. */
@Dao
interface TasteDao {
    @Query("SELECT * FROM taste_answers")
    suspend fun answers(): List<TasteAnswerEntity>

    /** Le serveur renvoie toujours la liste entière. */
    @Transaction
    suspend fun replaceAnswers(answers: List<TasteAnswerEntity>) {
        clearAnswers()
        insertAnswers(answers)
    }

    @Transaction
    suspend fun replaceAnswersOf(userId: String, answers: List<TasteAnswerEntity>) {
        clearAnswersOf(userId)
        insertAnswers(answers)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnswers(answers: List<TasteAnswerEntity>)

    @Query("DELETE FROM taste_answers WHERE userId = :userId")
    suspend fun clearAnswersOf(userId: String)

    @Query("DELETE FROM taste_answers")
    suspend fun clearAnswers()

    /** La note d'un autre reste secrète jusqu'à la révélation, même si le serveur l'avait donnée trop tôt. */
    @Query(
        """
        SELECT meal.id AS mealId, eater.userId AS personId, eater.menuItemId AS dishId, meal.placeId, meal.eatenAt,
            CASE WHEN meal.isRevealed OR eater.userId IN (SELECT userId FROM sync_state) THEN eater.taste END AS taste,
            meal.isRevealed
        FROM meal_dish_eaters AS eater INNER JOIN meals AS meal ON meal.id = eater.mealId
        WHERE meal.id NOT IN (SELECT subjectId FROM outbox WHERE kind = 'DELETE_MEAL')
        ORDER BY meal.eatenAt, meal.id, eater.menuItemId, eater.userId
        """
    )
    suspend fun eatenDishes(): List<EatenDishRow>

    /** Plats retirés compris : ils disent encore ce que chacun aime. */
    @Query("SELECT * FROM menu_items WHERE id IN (SELECT menuItemId FROM meal_dish_eaters)")
    suspend fun tastedItems(): List<MenuItemEntity>
}

@Dao
interface SkippedPlaceDao {
    @Query("SELECT * FROM skipped_places ORDER BY skippedAt")
    suspend fun all(): List<SkippedPlaceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(place: SkippedPlaceEntity)

    /** Seulement le soir en cours : les soirs d'avant comptent encore un peu. */
    @Query("DELETE FROM skipped_places WHERE placeId = :placeId AND hiddenUntil > :now")
    suspend fun undo(placeId: String, now: Long)

    @Query("DELETE FROM skipped_places WHERE skippedAt < :limit")
    suspend fun removeBefore(limit: Long)

    @Query("DELETE FROM skipped_places")
    suspend fun clear()
}

package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** [type] garde le texte du serveur : une valeur encore inconnue ne doit pas faire échouer la réception. */
@Entity(tableName = "places")
data class PlaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val address: String?,
    val type: String,
    /** Autres noms, pour la recherche. */
    val aliases: List<String>,
    val latitude: Double,
    val longitude: Double
)

/** Pas de clé étrangère vers le lieu : un plat peut arriver une page avant lui. */
@Entity(tableName = "menu_items", indices = [Index("placeId")])
data class MenuItemEntity(
    @PrimaryKey val id: String,
    val placeId: String,
    val name: String,
    val category: String,
    val price: Long?,
    val ingredients: String?,
    val isRetired: Boolean
)

/** Pas de clé étrangère, pour la même raison que [MenuItemEntity]. */
@Entity(tableName = "favorites", primaryKeys = ["userId", "placeId"])
data class FavoriteEntity(val userId: String, val placeId: String)

data class MenuItemProgress(
    val id: String,
    val placeId: String,
    val name: String,
    val category: String,
    val ingredients: String?,
    val isTasted: Boolean,
    val average: Double?
)

data class PlacePhoto(val placeId: String, val thumbnailUrl: String)

@Dao
interface PlaceDao {
    @Query("SELECT * FROM places")
    fun observePlaces(): Flow<List<PlaceEntity>>

    /** Même règle que le serveur : un plat retiré ne compte plus, sauf si la bande l'a goûté. */
    @Query(
        """
        SELECT item.id, item.placeId, item.name, item.category, item.ingredients,
            COUNT(eater.userId) > 0 AS isTasted, AVG(eater.taste) AS average
        FROM menu_items AS item LEFT JOIN meal_dish_eaters AS eater ON eater.menuItemId = item.id
        GROUP BY item.id HAVING item.isRetired = 0 OR COUNT(eater.userId) > 0
        ORDER BY item.name
        """
    )
    fun observeMenu(): Flow<List<MenuItemProgress>>

    /** Photos de la bande, celles du repas le plus récent d'abord. */
    @Query(
        """
        SELECT meal.placeId, photo.thumbnailUrl
        FROM photos AS photo INNER JOIN meals AS meal ON meal.id = photo.mealId
        ORDER BY meal.eatenAt DESC, photo.id
        """
    )
    fun observePhotos(): Flow<List<PlacePhoto>>

    @Query("SELECT name FROM places WHERE id = :id")
    suspend fun nameOf(id: String): String?

    @Upsert
    suspend fun savePlaces(places: List<PlaceEntity>)

    @Upsert
    suspend fun saveMenu(items: List<MenuItemEntity>)

    @Query("DELETE FROM places WHERE id = :id")
    suspend fun delete(id: String)

    /** Un lieu encore en attente d'envoi n'existe que sur ce téléphone : il reste. */
    @Query("DELETE FROM places WHERE id NOT IN (SELECT subjectId FROM outbox)")
    suspend fun clearReceivedPlaces()

    @Query("DELETE FROM menu_items")
    suspend fun clearMenu()
}

@Dao
interface FavoriteDao {
    /** Le serveur renvoie toujours la liste entière. */
    @Transaction
    suspend fun replace(favorites: List<FavoriteEntity>) {
        clear()
        insert(favorites)
    }

    @Insert
    suspend fun insert(favorites: List<FavoriteEntity>)

    @Query("DELETE FROM favorites")
    suspend fun clear()
}

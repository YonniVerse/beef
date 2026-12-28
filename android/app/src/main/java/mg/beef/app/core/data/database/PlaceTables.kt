package mg.beef.app.core.data.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import mg.beef.app.core.data.api.SizePayload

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
    val longitude: Double,
    val phone: String? = null,
    val openingHours: String? = null,
    @ColumnInfo(defaultValue = "0") val isClosed: Boolean = false,
    val photoUrl: String? = null,
    val photoThumbnailUrl: String? = null,
    val photoCredit: String? = null,
    @ColumnInfo(defaultValue = "0") val isFromCommunity: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isVerified: Boolean = false,
    /** Retiré de la carte par l'administration. Il reste ici pour ses anciens repas. */
    @ColumnInfo(defaultValue = "0") val isHidden: Boolean = false,
    /** Pas encore accepté : seule la bande de son auteur le voit. */
    @ColumnInfo(defaultValue = "0") val isPending: Boolean = false,
    /** Ajouté par le compte connecté : le serveur le dit, sans nommer les autres auteurs. */
    @ColumnInfo(defaultValue = "0") val isMine: Boolean = false
)

/** Pas de clé étrangère vers le lieu : un plat peut arriver une page avant lui. */
@Entity(tableName = "menu_items", indices = [Index("placeId")])
data class MenuItemEntity(
    @PrimaryKey val id: String,
    val placeId: String,
    val name: String,
    val category: String,
    val sizes: List<SizePayload>,
    val ingredients: String?,
    val section: String?,
    val position: Int,
    val tags: List<String>,
    val note: String?,
    val isCounted: Boolean,
    val isRetired: Boolean,
    @ColumnInfo(defaultValue = "0") val isFromCommunity: Boolean = false,
    val priceChangedAt: Long? = null
)

/** Pas de clé étrangère, pour la même raison que [MenuItemEntity]. */
@Entity(tableName = "favorites", primaryKeys = ["userId", "placeId"])
data class FavoriteEntity(val userId: String, val placeId: String)

data class MenuItemProgress(@Embedded val item: MenuItemEntity, val isTasted: Boolean, val average: Double?)

@Dao
interface PlaceDao {
    @Query("SELECT * FROM places")
    fun observePlaces(): Flow<List<PlaceEntity>>

    @Query("SELECT name FROM places WHERE id = :id")
    suspend fun nameOf(id: String): String?

    @Upsert
    suspend fun savePlaces(places: List<PlaceEntity>)

    @Query("DELETE FROM places WHERE id = :id")
    suspend fun delete(id: String)

    /** Un lieu encore en attente d'envoi n'existe que sur ce téléphone : il reste. */
    @Query("DELETE FROM places WHERE id NOT IN (SELECT subjectId FROM outbox)")
    suspend fun clearReceived()

    /** Le serveur renvoie toujours la liste entière. */
    @Transaction
    suspend fun replaceFavorites(favorites: List<FavoriteEntity>) {
        clearFavorites()
        insertFavorites(favorites)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorites(favorites: List<FavoriteEntity>)

    /**
     * Les favoris reçus, corrigés de mes changements encore dans la file : chaque réception remplace la liste entière,
     * et ne doit pas faire clignoter un cœur qui n'est pas encore parti.
     */
    @Query(
        """
        SELECT userId, placeId FROM favorites WHERE NOT (
            userId IN (SELECT userId FROM sync_state)
            AND placeId IN (SELECT subjectId FROM outbox WHERE kind IN ('ADD_FAVORITE', 'REMOVE_FAVORITE'))
        )
        UNION
        SELECT account.userId, entry.subjectId FROM outbox AS entry, sync_state AS account
        WHERE entry.kind = 'ADD_FAVORITE'
        """
    )
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Delete
    suspend fun removeFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites")
    suspend fun clearFavorites()
}

package mg.beef.app.core.data.database

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert

/** Commande de la bande. Arrêtée sans [stoppedAt], sa durée est inconnue. [mealId] est le repas qui l'a reprise. */
@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val placeId: String,
    val mode: String,
    val startedAt: Long,
    val stoppedAt: Long? = null,
    val isStopped: Boolean = false,
    val mealId: String? = null
)

/** Commande lancée ici, que le serveur a réunie à [orderId]. Une page déjà ouverte garde l'ancien identifiant. */
@Entity(tableName = "order_aliases")
data class OrderAliasEntity(@PrimaryKey val id: String, val orderId: String)

data class OrderRow(@Embedded val order: OrderEntity, val placeName: String)

@Dao
interface OrderDao : OrderAliasDao {
    /** Sans repas, de la plus ancienne à la plus récente. */
    @Query(
        """
        SELECT entry.*, place.name AS placeName
        FROM orders AS entry INNER JOIN places AS place ON place.id = entry.placeId
        WHERE entry.mealId IS NULL ORDER BY entry.startedAt, entry.id
        """
    )
    suspend fun open(): List<OrderRow>

    /** Ce qui attend l'envoi et change une commande, repas compris. */
    @Query(
        """
        SELECT * FROM outbox
        WHERE kind IN ('STOP_ORDER', 'CORRECT_ORDER', 'ABANDON_ORDER', 'RECORD_MEAL') ORDER BY position
        """
    )
    suspend fun pending(): List<OutboxEntity>

    @Upsert
    suspend fun save(orders: List<OrderEntity>)

    @Query("DELETE FROM orders WHERE id = :id")
    suspend fun delete(id: String)

    /** Même règle que le serveur : le repas a raison, même si son lieu ou son mode a été corrigé. */
    @Query("UPDATE orders SET mealId = :mealId WHERE id = :id")
    suspend fun link(id: String, mealId: String)

    @Query("UPDATE orders SET placeId = :newId WHERE placeId = :oldId")
    suspend fun moveToPlace(oldId: String, newId: String)

    @Query(
        "SELECT place.name FROM orders AS entry INNER JOIN places AS place ON place.id = entry.placeId " +
            "WHERE entry.id = :id"
    )
    suspend fun placeNameOf(id: String): String?

    /** Un départ qui attend son envoi n'existe que sur ce téléphone : il reste. */
    @Query("DELETE FROM orders WHERE id NOT IN (SELECT subjectId FROM outbox)")
    suspend fun clearReceived()
}

/** Les anciens identifiants des commandes réunies. */
interface OrderAliasDao {
    @Query("SELECT * FROM order_aliases")
    suspend fun aliases(): List<OrderAliasEntity>

    @Query("SELECT orderId FROM order_aliases WHERE id = :id")
    suspend fun orderIdOf(id: String): String?

    @Upsert
    suspend fun saveAlias(alias: OrderAliasEntity)

    /** Deux départs réunis l'un après l'autre : les anciens noms mènent tous au dernier. */
    @Query("UPDATE order_aliases SET orderId = :newId WHERE orderId = :oldId")
    suspend fun moveAliases(oldId: String, newId: String)

    @Query("DELETE FROM order_aliases")
    suspend fun clearAliases()
}

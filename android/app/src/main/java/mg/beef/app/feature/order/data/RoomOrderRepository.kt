package mg.beef.app.feature.order.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.NewOrderPayload
import mg.beef.app.core.data.api.OrderTimesPayload
import mg.beef.app.core.data.api.stopBody
import mg.beef.app.core.data.api.toEpochMillis
import mg.beef.app.core.data.api.toWireDate
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OrderEntity
import mg.beef.app.core.data.database.queue
import mg.beef.app.core.data.newId
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.domain.OrderRepository
import mg.beef.app.feature.order.domain.offeredAt
import mg.beef.app.feature.order.domain.withId

class RoomOrderRepository(private val database: BeefDatabase, private val scheduler: SyncScheduler) : OrderRepository {
    private val changes = database.invalidationTracker.createFlow(
        "orders",
        "order_aliases",
        "outbox",
        "places",
        "crew_members",
        "sync_state"
    )

    // Lu d'un seul bloc : un arrêt envoyé quitte la file au moment où il rejoint la commande.
    override val orders: Flow<List<Order>> =
        changes.map { database.withTransaction { database.readOrders() } }.distinctUntilChanged()

    override suspend fun find(id: String): Order? = database.withTransaction { database.readOrders().withId(id) }

    override suspend fun start(placeId: String, mode: MealMode, startedAt: Long): String {
        val id = database.withTransaction {
            database.readOrders().offeredAt(startedAt)
                .find { !it.isStopped && it.placeId == placeId && it.mode == mode }?.id
                ?: insert(NewOrderPayload(newId(), placeId, mode.code, startedAt.toWireDate()))
        }
        scheduler.request()
        return id
    }

    private suspend fun insert(order: NewOrderPayload): String {
        val selfId = checkNotNull(database.syncState().current()) { "Aucun compte" }.userId
        val startedAt = order.startedAt.toEpochMillis()
        database.orders.save(listOf(OrderEntity(order.id, selfId, order.placeId, order.mode, startedAt)))
        database.queue(EntryKind.START_ORDER, order.id, BeefJson.encodeToString(order))
        return order.id
    }

    override suspend fun stop(id: String, stoppedAt: Long?) = change(id) { order ->
        if (!order.isStopped) database.queue(EntryKind.STOP_ORDER, order.id, stopBody(stoppedAt), order.id)
    }

    override suspend fun correct(id: String, startedAt: Long?, stoppedAt: Long?) = change(id) { order ->
        val times = OrderTimesPayload(startedAt?.toWireDate(), stoppedAt?.toWireDate())
        database.queue(EntryKind.CORRECT_ORDER, order.id, BeefJson.encodeToString(times), order.id)
    }

    /** Le départ reste dans la file : il a pu arriver sans que la réponse nous parvienne. */
    override suspend fun abandon(id: String) = change(id) { order ->
        database.outbox().removeDependents(order.id)
        database.queue(EntryKind.ABANDON_ORDER, order.id, body = "", order.id)
    }

    /** Sans effet si elle vient d'être finie par quelqu'un d'autre. */
    private suspend fun change(id: String, write: suspend (Order) -> Unit) {
        database.withTransaction { database.readOrders().withId(id)?.let { write(it) } }
        scheduler.request()
    }
}

/** Le serveur a pu réunir cette commande à une autre depuis que la page est ouverte. */
suspend fun BeefDatabase.currentOrderId(orderId: String): String = orders.orderIdOf(orderId) ?: orderId

package mg.beef.app.feature.order

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.domain.OrderRepository
import mg.beef.app.feature.order.domain.withId

/** Commandes numérotées `o1`, `o2`, dans l'ordre des départs. */
class MemoryOrders : OrderRepository {
    override val orders = MutableStateFlow(emptyList<Order>())

    override suspend fun find(id: String) = orders.value.withId(id)

    override suspend fun start(placeId: String, mode: MealMode, startedAt: Long): String {
        val order = Order("o${orders.value.size + 1}", "ana", "Ana", placeId, placeId, mode, startedAt)
        orders.update { it + order }
        return order.id
    }

    override suspend fun stop(id: String, stoppedAt: Long?) =
        change(id) { it.copy(isStopped = true, stoppedAt = stoppedAt) }

    override suspend fun correct(id: String, startedAt: Long?, stoppedAt: Long?) =
        change(id) { it.copy(startedAt = startedAt ?: it.startedAt, stoppedAt = stoppedAt ?: it.stoppedAt) }

    override suspend fun abandon(id: String) = orders.update { known -> known.filter { it.id != id } }

    private fun change(id: String, edit: (Order) -> Order) =
        orders.update { known -> known.map { if (it.id == id) edit(it) else it } }
}

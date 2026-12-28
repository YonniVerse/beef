package mg.beef.app.feature.order.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.domain.OrderAlerts
import mg.beef.app.feature.order.domain.OrderLink
import mg.beef.app.feature.order.domain.OrderRepository
import mg.beef.app.feature.order.domain.offeredAt
import mg.beef.app.feature.order.domain.withId

/** Les commandes de la bande et ce qu'on y change. [links] reçoit ce qui est touché dans une notification. */
class OrdersViewModel(
    private val repository: OrderRepository,
    private val alerts: OrderAlerts,
    private val links: MutableStateFlow<OrderLink?>,
    private val now: () -> Long
) : ViewModel() {
    /** Nul le temps de lire le téléphone. */
    val orders: StateFlow<List<Order>?> = repository.orders.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val link: StateFlow<OrderLink?> = links.asStateFlow()

    /** [onStarted] reçoit la commande une fois visible : sa page ne s'ouvre jamais vide. */
    fun start(placeId: String, mode: MealMode, onStarted: (String) -> Unit) {
        viewModelScope.launch {
            val id = repository.start(placeId, mode, now())
            orders.first { it?.withId(id) != null }
            onStarted(id)
        }
    }

    /** [stoppedAt] nul : personne ne sait. [onStopped] ouvre le repas, qui relit l'attente. */
    fun stop(id: String, stoppedAt: Long?, onStopped: () -> Unit) {
        viewModelScope.launch {
            repository.stop(id, stoppedAt)
            onStopped()
        }
    }

    fun serve(id: String, onStopped: () -> Unit) = stop(id, now(), onStopped)

    fun correct(id: String, startedAt: Long?, stoppedAt: Long?) {
        viewModelScope.launch { repository.correct(id, startedAt, stoppedAt) }
    }

    fun abandon(id: String) {
        viewModelScope.launch { repository.abandon(id) }
    }

    /** Une commande déjà finie ne s'ouvre pas. Oubliée ou arrêtée ailleurs, elle montre sa page. */
    fun follow(link: OrderLink, onOpen: (Order) -> Unit, onServed: (Order) -> Unit) {
        links.value = null
        viewModelScope.launch {
            val order = orders.filterNotNull().first().offeredAt(now()).withId(link.orderId) ?: return@launch
            val canServe = link.isServed && !order.isStopped && !order.isForgotten(now())
            if (canServe) serve(order.id) { onServed(order) } else onOpen(order)
        }
    }

    fun shouldAskPermission(): Boolean = alerts.shouldAsk()

    fun onPermissionGiven() {
        viewModelScope.launch { alerts.refresh() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                OrdersViewModel(
                    services.orderRepository,
                    services.orderNotices,
                    services.orderLink,
                    System::currentTimeMillis
                )
            }
        }
    }
}

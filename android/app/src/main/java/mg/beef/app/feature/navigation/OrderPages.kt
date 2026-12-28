package mg.beef.app.feature.navigation

import android.Manifest.permission.POST_NOTIFICATIONS
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import mg.beef.app.R
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.domain.offeredAt
import mg.beef.app.feature.order.domain.withId
import mg.beef.app.feature.order.ui.OrderActions
import mg.beef.app.feature.order.ui.OrderListScreen
import mg.beef.app.feature.order.ui.OrderScreen
import mg.beef.app.feature.order.ui.OrdersViewModel
import mg.beef.app.feature.order.ui.rememberNow

/** [isNew] : elle vient d'être lancée ici, c'est le moment de demander à notifier. */
@Serializable
data class OrderKey(val orderId: String, val isNew: Boolean = false) : NavKey

@Serializable
data object OrderListKey : NavKey

/** Les commandes de la bande et les pages qu'elles ouvrent. */
class OrderLinks(
    val orders: List<Order>,
    val viewModel: OrdersViewModel,
    private val pages: MutableList<NavKey>,
    val gate: CrewGate
) {
    fun at(placeId: String): Order? = orders.find { it.placeId == placeId }

    fun start(placeId: String, mode: MealMode) = gate.through {
        viewModel.start(placeId, mode) { push(OrderKey(it, isNew = true)) }
    }

    fun open(order: Order) = push(OrderKey(order.id))

    fun openStrip() {
        // Un appui pendant que l'étiquette s'efface ne mène nulle part.
        if (orders.isEmpty()) return
        orders.singleOrNull()?.let(::open) ?: push(OrderListKey)
    }

    /** Le repas prend la place de la commande : le fermer ne ramène pas à un chrono arrêté. */
    fun record(order: Order) = gate.through {
        if (pages.last() is OrderKey) pages.removeAt(pages.lastIndex)
        push(RecordMealKey(order.placeId, isChosen = true, orderId = order.id))
    }

    /** Un double appui n'ouvre pas deux fois la même page. */
    private fun push(page: NavKey) {
        if (pages.last() != page) pages.add(page)
    }
}

/** Suit aussi ce qui a été touché dans une notification. */
@Composable
fun rememberOrderLinks(pages: MutableList<NavKey>, gate: CrewGate): OrderLinks {
    val viewModel: OrdersViewModel = viewModel(factory = OrdersViewModel.Factory)
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val now = rememberNow()
    val offered by remember(orders) { derivedStateOf { orders.orEmpty().offeredAt(now.value) } }
    val links = remember(offered, pages, gate) { OrderLinks(offered, viewModel, pages, gate) }
    FollowOrderLink(links)
    return links
}

@Composable
private fun FollowOrderLink(links: OrderLinks) {
    val link by links.viewModel.link.collectAsStateWithLifecycle()
    LaunchedEffect(link) {
        link?.let { followed ->
            links.viewModel.follow(
                link = followed,
                onOpen = links::open,
                onServed = links::record
            )
        }
    }
}

fun EntryProviderScope<NavKey>.orderEntries(pages: MutableList<NavKey>, links: () -> OrderLinks) {
    entry<OrderKey> { key -> OrderPage(key, links(), onClose = { pages.closePage(key) }) }
    entry<OrderListKey> { key ->
        OrderListScreen(links().orders, onClose = { pages.closePage(key) }, onOpen = { links().open(it) })
    }
}

@Composable
private fun OrderPage(key: OrderKey, links: OrderLinks, onClose: () -> Unit) {
    val viewModel = links.viewModel
    if (key.isNew) AskToNotifyOnce(viewModel)
    // Abandonnée ou reprise par un repas, ici ou ailleurs : la page n'a plus de sens.
    LaunchedEffect(key) {
        viewModel.orders.first { it?.withId(key.orderId) != null }
        viewModel.orders.first { it?.withId(key.orderId) == null }
        onClose()
    }
    val order = links.orders.withId(key.orderId)
    if (order == null) {
        PageFrame(stringResource(R.string.order_list_title), onClose) {
            Text(stringResource(R.string.order_gone), Modifier.padding(horizontal = 20.dp))
        }
        return
    }
    OrderScreen(
        order = order,
        actions = OrderActions(
            onClose = onClose,
            onServed = { viewModel.serve(order.id) { links.record(order) } },
            onStop = { stoppedAt -> viewModel.stop(order.id, stoppedAt) { links.record(order) } },
            onRecordMeal = { links.record(order) },
            onCorrect = { startedAt, stoppedAt -> viewModel.correct(order.id, startedAt, stoppedAt) },
            onAbandon = { viewModel.abandon(order.id) }
        )
    )
}

/** Refusée, le chrono marche quand même dans l'app et la question ne revient pas. */
@Composable
private fun AskToNotifyOnce(viewModel: OrdersViewModel) {
    val request = rememberLauncherForActivityResult(RequestPermission()) { isGiven ->
        if (isGiven) viewModel.onPermissionGiven()
    }
    LaunchedEffect(Unit) {
        val canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        if (canAsk && viewModel.shouldAskPermission()) request.launch(POST_NOTIFICATIONS)
    }
}

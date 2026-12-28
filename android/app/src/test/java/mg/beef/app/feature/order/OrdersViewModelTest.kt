package mg.beef.app.feature.order

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.order.domain.OrderAlerts
import mg.beef.app.feature.order.domain.OrderLink
import mg.beef.app.feature.order.ui.OrdersViewModel
import mg.beef.app.feature.order.ui.clockText
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val HOUR = 3_600_000L

@OptIn(ExperimentalCoroutinesApi::class)
class OrdersViewModelTest {
    private val repository = MemoryOrders()
    private val links = MutableStateFlow<OrderLink?>(null)
    private var now = 0L
    private val events = mutableListOf<String>()
    private val viewModel by lazy { OrdersViewModel(repository, NoAlerts, links) { now } }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun touchServed() = viewModel.follow(OrderLink("o1", isServed = true), {
        events += "page ${it.id}"
    }, { events += "repas ${it.id}" })

    @Test
    fun `la commande est visible avant que sa page s'ouvre`() {
        viewModel.start("p1", MealMode.DELIVERY) { events += "$it ${viewModel.orders.value?.size}" }

        assertEquals(listOf("o1 1"), events)
    }

    @Test
    fun `« C'est servi » dans la notification arrête et ouvre le repas`() {
        viewModel.start("p1", MealMode.DELIVERY) { }
        now = HOUR
        touchServed()

        assertEquals(listOf("repas o1"), events)
        assertEquals(HOUR, repository.orders.value.single().stoppedAt)
        assertNull(links.value)
    }

    @Test
    fun `oubliée depuis plus de trois heures, elle demande la durée au lieu de s'arrêter`() {
        viewModel.start("p1", MealMode.DELIVERY) { }
        now = 4 * HOUR
        touchServed()

        assertEquals(listOf("page o1"), events)
        assertFalse(repository.orders.value.single().isStopped)
    }

    @Test
    fun `arrêtée par quelqu'un d'autre, elle montre sa page, et finie elle n'ouvre rien`() {
        viewModel.start("p1", MealMode.DELIVERY) { }
        viewModel.stop("o1", stoppedAt = 10) { }
        now = HOUR
        touchServed()
        viewModel.abandon("o1")
        touchServed()

        assertEquals(listOf("page o1"), events)
        assertTrue(repository.orders.value.isEmpty())
    }

    @Test
    fun `une notification restée plus de 48 heures n'ouvre rien`() {
        viewModel.start("p1", MealMode.DELIVERY) { }
        now = 49 * HOUR
        touchServed()

        assertTrue(events.isEmpty())
    }

    @Test
    fun `le temps s'écrit en minutes, puis en heures`() {
        assertEquals("04:09", clockText(249_900))
        assertEquals("1:04:09", clockText(HOUR + 249_000))
    }
}

private object NoAlerts : OrderAlerts {
    override fun shouldAsk() = false

    override suspend fun refresh() = Unit
}

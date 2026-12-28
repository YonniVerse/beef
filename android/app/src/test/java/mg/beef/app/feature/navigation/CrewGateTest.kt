package mg.beef.app.feature.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.MutableStateFlow
import mg.beef.app.feature.crew.aloneCrew
import mg.beef.app.feature.crew.crewWith
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.order.MemoryOrders
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.ui.OrdersViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class CrewGateTest {
    private var openedCount = 0
    private var refusedCount = 0

    @Test
    fun `seul, une action à plusieurs dit pourquoi au lieu de s'ouvrir`() {
        CrewGate(aloneCrew) { refusedCount++ }.through { openedCount++ }
        assertEquals(0 to 1, openedCount to refusedCount)

        CrewGate(crewWith("Chloé")) { refusedCount++ }.through { openedCount++ }
        assertEquals(1 to 1, openedCount to refusedCount)
    }

    @Test
    fun `une commande servie n'ouvre pas de repas quand on est resté seul`() {
        val pages = mutableListOf<NavKey>(NoPageKey, OrderKey("o1"))
        val order = Order("o1", "ana", "Ana", "p1", "Le Lieu", MealMode.DELIVERY, startedAt = 0, isStopped = true)
        val viewModel = OrdersViewModel(MemoryOrders(), NoAlerts, MutableStateFlow(null)) { 0 }

        OrderLinks(listOf(order), viewModel, pages, CrewGate(aloneCrew) { refusedCount++ }).record(order)

        assertEquals(listOf(NoPageKey, OrderKey("o1")), pages)
        assertEquals(1, refusedCount)
    }
}

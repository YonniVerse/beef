package mg.beef.app.feature.order

import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.domain.OrderProblem
import mg.beef.app.feature.order.domain.findTimeProblem
import mg.beef.app.feature.order.domain.offeredAt
import mg.beef.app.feature.order.domain.toMealDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MINUTE = 60_000L
private const val START = 1_000 * MINUTE

class OrderTest {
    private val running = Order("o1", "ana", "Ana", "p1", "Lieu", MealMode.DELIVERY, START)

    private fun served(after: Long) = running.copy(isStopped = true, stoppedAt = START + after)

    @Test
    fun `le temps vient de l'heure de départ, jamais négatif`() {
        assertEquals(5 * MINUTE, running.elapsedAt(START + 5 * MINUTE))
        assertEquals(0, running.elapsedAt(START - MINUTE))
    }

    @Test
    fun `au-delà de trois heures, un chrono qui tourne est oublié`() {
        assertFalse(running.isForgotten(START + 180 * MINUTE))
        assertTrue(running.isForgotten(START + 180 * MINUTE + 1))
        assertFalse(served(after = 10 * MINUTE).isForgotten(START + 500 * MINUTE))
    }

    @Test
    fun `48 heures après son départ, une commande n'est plus proposée, en cours ou servie`() {
        val orders = listOf(running, served(after = 10 * MINUTE))

        assertEquals(orders, orders.offeredAt(START + 48 * 60 * MINUTE))
        assertTrue(orders.offeredAt(START + 48 * 60 * MINUTE + 1).isEmpty())
    }

    @Test
    fun `le brouillon reprend lieu, mode, heure et attente`() {
        val draft = served(after = 25 * MINUTE + 20_000).toMealDraft("m1", "ben")

        assertEquals("p1" to MealMode.DELIVERY, draft.placeId to draft.mode)
        assertEquals(START + 25 * MINUTE + 20_000, draft.eatenAt)
        assertEquals(25, draft.extras.waitMinutes)
        assertEquals("o1" to "ben", draft.orderId to draft.authorId)
    }

    @Test
    fun `sans durée connue, l'attente reste vide et l'heure est celle de la commande`() {
        val draft = running.copy(isStopped = true).toMealDraft("m1", "ben")

        assertNull(draft.extras.waitMinutes)
        assertEquals(START, draft.eatenAt)
    }

    @Test
    fun `une attente que le repas refuserait n'est pas arrondie`() {
        assertEquals(1, served(after = 5_000).waitMinutes)
        assertEquals(600, served(after = 600 * MINUTE).waitMinutes)
        assertNull(served(after = 601 * MINUTE).waitMinutes)
    }

    @Test
    fun `les heures corrigées restent dans l'ordre et dans le passé`() {
        val now = START + 60 * MINUTE

        assertNull(findTimeProblem(START, stoppedAt = null, now))
        assertNull(findTimeProblem(START, START, now))
        assertEquals(OrderProblem.IN_FUTURE, findTimeProblem(now + 1, stoppedAt = null, now))
        assertEquals(OrderProblem.IN_FUTURE, findTimeProblem(START, now + 1, now))
        assertEquals(OrderProblem.SERVED_BEFORE_ORDER, findTimeProblem(START, START - 1, now))
    }
}

package mg.beef.app.feature.order

import android.app.Application
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.ui.OrderStrip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w360dp-h740dp-mdpi")
class OrderStripTest {
    @get:Rule
    val screen = ScreenRule()
    private val order = Order("o1", "ana", "Ana", "p1", "Le Lieu", MealMode.TAKEAWAY, startedAt = 0, isStopped = true)

    private fun heightOf(orders: List<Order>): Int {
        screen.show { OrderStrip(orders, { }) }
        return screen.heightOf(screen.texts().first { "Le Lieu" in it })
    }

    @Test
    fun `une commande tient sur une ligne, même en très grand texte et avec un long nom`() {
        val long = order.copy(placeName = "Le Lieu du bout de la grande jetée")
        listOf(1f, 2f).forEach { scale ->
            RuntimeEnvironment.setFontScale(scale)
            val line = heightOf(listOf(order))
            assertEquals("à $scale", line, heightOf(listOf(long)))
            assertEquals("à $scale", line, heightOf(listOf(order, long)))
        }
    }

    @Test
    fun `la ligne dit encore où en est la commande`() {
        screen.show { OrderStrip(listOf(order), { }) }

        assertTrue(screen.texts().toString(), screen.texts().any { it == "Le Lieu, repas à ajouter" })
        assertTrue(screen.isShown("Ajouter"))
    }
}

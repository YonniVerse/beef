package mg.beef.app.feature.order

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import androidx.core.content.getSystemService
import androidx.work.Configuration
import androidx.work.WorkManager
import kotlinx.coroutines.runBlocking
import mg.beef.app.R
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.notification.data.PhoneAlerts
import mg.beef.app.feature.order.data.OrderNotices
import mg.beef.app.feature.order.data.readOrderLink
import mg.beef.app.feature.order.domain.OrderLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val HOUR = 3_600_000L

/** Le système garde les notifications : chaque [OrderNotices] neuf est une app relancée. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class OrderNoticesTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val manager = checkNotNull(context.getSystemService<NotificationManager>())
    private val repository = MemoryOrders()
    private var now = 10 * HOUR

    @Before
    fun setUp() {
        if (!WorkManager.isInitialized()) WorkManager.initialize(context, Configuration.Builder().build())
        shadowOf(context).grantPermissions(POST_NOTIFICATIONS)
        runBlocking { repository.start("p1", MealMode.TAKEAWAY, startedAt = now) }
        repository.orders.value = repository.orders.value.map { it.copy(isStartedHere = true) }
    }

    private fun notices() = OrderNotices(context, repository, PhoneAlerts(context, hasPush = false)) { now }

    private fun refresh(notices: OrderNotices = notices()) = runBlocking { notices.refresh() }

    private fun shown(): List<Notification> = manager.activeNotifications.map { it.notification }

    private fun Notification.title() = extras.getString(Notification.EXTRA_TITLE)

    @Test
    fun `le chronomètre du système part de l'heure gardée, même après un redémarrage`() {
        now += HOUR
        refresh()

        val notice = shown().single()
        assertEquals(10 * HOUR, notice.`when`)
        assertTrue(notice.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertTrue(notice.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertFalse("Le lieu ne se lit pas sur un écran verrouillé", "p1" in notice.extras.toString())
    }

    @Test
    fun `« C'est servi » mène à la commande`() {
        refresh()

        val intent: Intent = shadowOf(shown().single().actions.single().actionIntent).savedIntent
        assertEquals(OrderLink("o1", isServed = true), intent.readOrderLink())
    }

    @Test
    fun `au bout de trois heures, elle demande la durée`() {
        now += 4 * HOUR
        refresh()

        val notice = shown().single()
        assertEquals(context.getString(R.string.order_notice_forgotten), notice.title())
        val intent = shadowOf(notice.actions.single().actionIntent).savedIntent
        assertEquals(OrderLink("o1", isServed = false), intent.readOrderLink())
    }

    @Test
    fun `48 heures après le départ, elle s'éteint`() {
        refresh()
        now += 49 * HOUR
        refresh()

        assertTrue(shown().isEmpty())
    }

    @Test
    fun `arrêtée par un autre, elle s'éteint, même dans une app relancée`() {
        refresh()
        runBlocking { repository.stop("o1", stoppedAt = now) }
        refresh()

        assertTrue(shown().isEmpty())
    }

    @Test
    fun `balayée, elle ne revient pas à chaque synchronisation`() {
        val notices = notices()
        refresh(notices)
        manager.cancelAll()
        refresh(notices)

        assertTrue(shown().isEmpty())
    }

    @Test
    fun `la commande d'un autre ne notifie pas ce téléphone`() {
        repository.orders.value = repository.orders.value.map { it.copy(isStartedHere = false) }
        refresh()

        assertTrue(shown().isEmpty())
    }

    @Test
    fun `l'autorisation ne se demande qu'une fois`() {
        assertFalse("Déjà donnée", notices().shouldAsk())
        shadowOf(context).denyPermissions(POST_NOTIFICATIONS)
        shadowOf(manager).setNotificationsEnabled(false)

        assertTrue(notices().shouldAsk())
        assertFalse(notices().shouldAsk())
    }
}

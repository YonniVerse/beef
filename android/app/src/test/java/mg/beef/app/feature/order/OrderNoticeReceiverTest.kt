package mg.beef.app.feature.order

import android.app.Application
import android.content.Intent
import androidx.work.Configuration
import androidx.work.WorkManager
import java.util.UUID
import mg.beef.app.feature.order.data.OrderNoticeReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Au redémarrage, Android réveille le récepteur, qui demande de remettre les notifications. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class OrderNoticeReceiverTest {
    private val context: Application = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        if (!WorkManager.isInitialized()) WorkManager.initialize(context, Configuration.Builder().build())
    }

    /** Une demande plus récente remplace la précédente. */
    private fun requestedId(): UUID? =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork("order-restore").get().singleOrNull()?.id

    private fun receive(action: String) = OrderNoticeReceiver().onReceive(context, Intent(action))

    @Test
    fun `un redémarrage et une mise à jour réveillent le récepteur déclaré`() {
        listOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED).forEach { action ->
            val receivers = context.packageManager
                .queryBroadcastReceivers(Intent(action).setPackage(context.packageName), 0)
                .map { it.activityInfo.name }
            assertEquals(action, 1, receivers.count { it == OrderNoticeReceiver::class.java.name })

            val before = requestedId()
            receive(action)
            assertNotEquals(action, before, requestedId())
        }
    }

    @Test
    fun `un autre message ne demande rien`() {
        val before = requestedId()
        receive(Intent.ACTION_TIMEZONE_CHANGED)

        assertEquals(before, requestedId())
    }
}

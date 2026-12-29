package mg.beef.app.feature.notification

import android.app.Application
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkManager
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.notification.data.BeefMessagingService
import mg.beef.app.feature.notification.data.PushReception
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class PushReceptionTest {
    private var outcome = SyncOutcome.DONE
    private var isKnown = true
    private val events = mutableListOf<String>()
    private val reception = PushReception(
        synchronize = { outcome.also { events += "synchronise" } },
        show = { id -> isKnown.also { events += "montre $id" } }
    )

    private fun receive() = runBlocking { reception.receive("n1") }

    @Test
    fun `le téléphone lit d'abord le serveur, puis affiche`() {
        assertEquals(true, receive())
        assertEquals(listOf("synchronise", "montre n1"), events)
    }

    @Test
    fun `sans réseau, on réessaie, sauf si elle est déjà là`() {
        outcome = SyncOutcome.RETRY_LATER
        assertEquals(true, receive())

        isKnown = false
        assertEquals(false, receive())

        outcome = SyncOutcome.SIGNED_OUT
        assertEquals("Plus de session : rien à attendre", true, receive())
    }

    @Test
    fun `un message Firebase demande un passage, un message sans identifiant non`() {
        val context = RuntimeEnvironment.getApplication()
        if (!WorkManager.isInitialized()) WorkManager.initialize(context, Configuration.Builder().build())
        val service = Robolectric.buildService(BeefMessagingService::class.java).create().get()
        val message = RemoteMessage.Builder("x").addData("type", "photos_added")
        service.onMessageReceived(message.build())
        service.onMessageReceived(message.addData("notificationId", "n9").build())

        val work = WorkManager.getInstance(context).getWorkInfosForUniqueWork("notice-n9").get().single()
        assertEquals(NetworkType.CONNECTED, work.constraints.requiredNetworkType)
    }
}

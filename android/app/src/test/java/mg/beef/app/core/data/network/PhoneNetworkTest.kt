package mg.beef.app.core.data.network

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

/** Un réseau ne compte que si Android a vérifié qu'il mène quelque part. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class PhoneNetworkTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val manager = shadowOf(context.getSystemService(ConnectivityManager::class.java))
    private val network = PhoneNetwork(context)

    private fun give(vararg capabilities: Int) {
        val given = ShadowNetworkCapabilities.newInstance()
        capabilities.forEach { shadowOf(given).addCapability(it) }
        val active = context.getSystemService(ConnectivityManager::class.java).activeNetwork
        manager.setNetworkCapabilities(active, given)
    }

    @Test
    fun `un réseau vérifié suffit`() {
        give(NetworkCapabilities.NET_CAPABILITY_INTERNET, NetworkCapabilities.NET_CAPABILITY_VALIDATED)

        assertTrue(network.isOnline())
        assertTrue(runBlocking { network.isOnlineNow.first() })
    }

    @Test
    fun `un wifi sans issue ne compte pas`() {
        give(NetworkCapabilities.NET_CAPABILITY_INTERNET)

        assertFalse(network.isOnline())
        assertFalse(runBlocking { network.isOnlineNow.first() })
    }

    @Test
    fun `sans aucun réseau, Beef est hors ligne`() {
        manager.setDefaultNetworkActive(false)
        manager.setActiveNetworkInfo(null)

        assertFalse(network.isOnline())
    }
}

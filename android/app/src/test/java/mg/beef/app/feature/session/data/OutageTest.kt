package mg.beef.app.feature.session.data

import android.app.Application
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.ServerRule
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.domain.SessionResult
import mockwebserver3.MockResponse
import mockwebserver3.SocketEffect
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class OutageTest {
    @get:Rule
    val phone = ServerRule()
    private val repository by lazy {
        val store = AccountStore(phone.database, phone.photos)
        AccountRepository(phone.api, phone.tokens, store, phone.scheduler, { }, { })
    }

    private fun failedSignIn(): SessionError =
        (runBlocking { repository.signIn("google") } as SessionResult.Failed).error

    private fun stall() = phone.server.enqueue(MockResponse.Builder().onRequestStart(SocketEffect.Stall).build())

    @Test
    fun `un serveur éteint ne se dit pas comme une absence de réseau`() {
        stall()
        assertEquals("Délai dépassé", SessionError.SERVICE_UNAVAILABLE, failedSignIn())
        phone.answer(503)
        assertEquals("Panne", SessionError.SERVICE_UNAVAILABLE, failedSignIn())
        phone.server.close()
        assertEquals("Connexion refusée", SessionError.SERVICE_UNAVAILABLE, failedSignIn())
    }

    @Test
    fun `sans réseau validé par Android, c'est le réseau qui manque`() {
        phone.isOnline = false
        stall()
        assertEquals("Délai dépassé", SessionError.OFFLINE, failedSignIn())
        phone.server.close()
        assertEquals("Connexion refusée", SessionError.OFFLINE, failedSignIn())
    }
}

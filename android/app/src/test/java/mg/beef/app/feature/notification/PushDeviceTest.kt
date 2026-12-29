package mg.beef.app.feature.notification

import android.app.Application
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.line
import mg.beef.app.feature.notification.data.DeviceMemory
import mg.beef.app.feature.notification.data.PushDevice
import mg.beef.app.feature.session.domain.Session
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Le serveur sait vers quel téléphone envoyer, pour la bonne personne et tant qu'elle est connectée. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class PushDeviceTest {
    @get:Rule
    val server = ServerRule()
    private val source = FakePushSource()
    private val scheduler = CountingDeviceScheduler()
    private val session = MutableStateFlow<Session>(Session.SignedOut())
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private var now = TimeUnit.DAYS.toMillis(100)
    private val memory by lazy { DeviceMemory(RuntimeEnvironment.getApplication()) { now } }
    private val device by lazy {
        PushDevice(source, session, memory, scheduler, server.entryApi.profile::registerDevice)
    }

    @Before
    fun start() {
        source.onRegistered = { device.onRegistered("fid-1") }
        scope.launch { device.follow() }
    }

    @After
    fun stop() = scope.cancel()

    private fun signIn(crewId: String = "c1", token: String = "jeton") {
        runBlocking { server.tokens.save(token) }
        session.value = inCrew(crewId)
    }

    /** Le travail demandé, relancé comme le fait WorkManager. Rend faux s'il faudra réessayer. */
    private fun work(): Boolean {
        var isDone = true
        while (isDone && scheduler.isRequested) {
            scheduler.isRequested = false
            isDone = runBlocking { device.register() }
        }
        scheduler.isRequested = scheduler.isRequested || !isDone
        return isDone
    }

    private fun sent(): List<Pair<String, String?>> = generateSequence {
        server.server.takeRequest(0, TimeUnit.SECONDS)
    }.map { it.line() to it.body?.utf8() }.toList()

    private fun put(id: String) = "PUT /devices/current" to """{"installationId":"$id"}"""

    @Test
    fun `rien ne part avant l'entrée dans une bande, puis l'identifiant part une fois`() {
        session.value = Session.WithoutCrew
        assertFalse(scheduler.isRequested)

        signIn()
        server.answer(204)
        assertTrue(work())
        assertEquals(listOf(put("fid-1")), sent())
    }

    @Test
    fun `relancée dans la journée, l'app ne renvoie rien, le lendemain si`() {
        signIn()
        server.answer(204)
        work()
        sent()

        val reopened = CoroutineScope(Dispatchers.Unconfined)
        reopened.launch { device.follow() }
        assertFalse(scheduler.isRequested)

        now += TimeUnit.HOURS.toMillis(25)
        reopened.launch { device.follow() }
        server.answer(204)
        assertTrue(work())
        assertEquals(listOf(put("fid-1")), sent())
        reopened.cancel()
    }

    @Test
    fun `un identifiant renouvelé par Firebase repart`() {
        signIn()
        server.answer(204)
        work()
        device.onRegistered("fid-1")
        assertFalse("Le même n'a pas à repartir", scheduler.isRequested)

        device.onRegistered("fid-2")
        server.answer(204)
        work()

        assertEquals(listOf(put("fid-1"), put("fid-2")), sent())
    }

    @Test
    fun `sans réseau, l'envoi se retente jusqu'à réussir`() {
        source.isReachable = false
        signIn()
        assertFalse(work())

        source.isReachable = true
        server.answer(503)
        assertFalse(work())

        server.answer(204)
        assertTrue(work())
        assertEquals(listOf(put("fid-1"), put("fid-1")), sent())
        assertFalse(scheduler.isRequested)
    }

    @Test
    fun `à la déconnexion, le téléphone s'oublie et rien ne repart`() {
        signIn()
        server.answer(204)
        work()
        sent()

        session.value = Session.SignedOut()

        assertEquals(1, source.unregisterCount)
        assertNull(memory.installationId)
        device.onRegistered("fid-1")
        assertTrue(work())
        assertTrue(sent().isEmpty())
    }

    @Test
    fun `un autre compte, même dans la même bande, enregistre le téléphone pour lui`() {
        signIn()
        server.answer(204)
        work()
        sent()

        session.value = Session.SignedOut()
        signIn(token = "autre")
        server.answer(204)
        work()

        val request = checkNotNull(server.server.takeRequest(0, TimeUnit.SECONDS))
        assertEquals("PUT /devices/current", request.line())
        assertEquals("Bearer autre", request.headers["Authorization"])
    }

    @Test
    fun `quitter puis rejoindre la même bande enregistre de nouveau`() {
        signIn()
        server.answer(204)
        work()
        sent()

        session.value = Session.WithoutCrew
        session.value = inCrew()
        server.answer(204)
        work()

        assertEquals(listOf(put("fid-1")), sent())
    }
}

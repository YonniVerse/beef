package mg.beef.app.feature.session.data

import android.app.Application
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.crewJson
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionResult
import mockwebserver3.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** La bande est relue souvent pendant l'attente d'un pote. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class CrewCheckTest {
    @get:Rule
    val phone = ServerRule()
    private val repository by lazy {
        val store = AccountStore(phone.database, phone.photos)
        AccountRepository(phone.api, phone.tokens, store, phone.scheduler, { }, { })
    }
    private val alone = crewJson().replace("\"isReady\":true", "\"isReady\":false")

    private fun check(crew: String): SessionResult {
        phone.answer(200, """{"data":$crew}""")
        return runBlocking { repository.refreshCrew() }
    }

    private fun signIn() {
        phone.answer(200, """{"token":"jeton","user":{"id":"$USER_ID","name":"Ana","email":"","avatarUrl":null}}""")
        phone.answer(200, """{"data":$alone}""")
        runBlocking { repository.signIn("google") }
    }

    private fun session() = runBlocking { repository.session.first() }

    @Test
    fun `sans changement, rien d'autre n'est demandé au serveur`() {
        signIn()
        val before = phone.scheduler.requestCount

        repeat(3) { check(alone) }

        assertEquals(before, phone.scheduler.requestCount)
    }

    @Test
    fun `l'arrivée d'un pote ouvre la bande et lance une synchronisation`() {
        signIn()
        val before = phone.scheduler.requestCount

        assertEquals(SessionResult.Done, check(crewJson()))

        assertTrue((session() as Session.InCrew).crew.isReady)
        assertEquals(before + 1, phone.scheduler.requestCount)
    }

    @Test
    fun `une réponse arrivée après le départ ne ramène pas la bande`() {
        signIn()
        phone.receivedRequests()
        val late = MockResponse.Builder().body("""{"data":${crewJson()}}""").headersDelay(500, TimeUnit.MILLISECONDS)
        phone.server.enqueue(late.build())

        runBlocking {
            val check = async(Dispatchers.IO) { repository.refreshCrew() }
            phone.server.takeRequest()
            phone.database.crews().replace(null)
            check.await()
        }

        assertEquals(Session.WithoutCrew, session())
    }
}

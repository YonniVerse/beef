package mg.beef.app.feature.session.data

import android.app.Application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.crewJson
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.placeJson
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.feature.place.data.RoomPlaceRepository
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.domain.SessionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val NO_CREW = """{"code":"no_crew","message":""}"""

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class AccountRepositoryTest {
    @get:Rule
    val phone = ServerRule()
    private val repository by lazy {
        val store = AccountStore(phone.database)
        val synchronizer = phone.synchronizer { 0 }
        AccountRepository(phone.api, phone.tokens, store, phone.scheduler, { synchronizer.run() }, { })
    }

    private fun session() = runBlocking { repository.session.first() }

    private fun signIn(userId: String = USER_ID, crew: String? = crewJson()): SessionResult {
        phone.answer(
            200,
            """{"token":"jeton-$userId","user":{"id":"$userId","name":"Ana","email":"","avatarUrl":null}}"""
        )
        if (crew == null) phone.answer(404, NO_CREW) else phone.answer(200, """{"data":$crew}""")
        return runBlocking { repository.signIn("google") }
    }

    private fun addPlace() = runBlocking {
        RoomPlaceRepository(phone.database, phone.scheduler, Dispatchers.Default)
            .add(Place("p1", "Un", PlaceType.BAR, CityArea.center))
    }

    /** Le serveur ferme la session. */
    private fun expire() = runBlocking { phone.tokens.forget("jeton-$USER_ID") }

    @Test
    fun `la connexion retrouve la bande et lance la synchronisation`() {
        assertEquals(Session.SignedOut(), session())

        assertEquals(SessionResult.Done, signIn())

        val crew = (session() as Session.InCrew).crew
        assertEquals(listOf("Ana", "Ben"), crew.members.map { it.name })
        assertEquals(1, phone.scheduler.requestCount)
    }

    @Test
    fun `un compte sans bande arrive au choix de la bande`() {
        signIn(crew = null)

        assertEquals(Session.WithoutCrew, session())
    }

    @Test
    fun `un jeton Google refusé le dit`() {
        phone.answer(401, """{"code":"invalid_google_token","message":""}""")

        val result = runBlocking { repository.signIn("faux") }

        assertEquals(SessionResult.Failed(SessionError.SIGN_IN_REFUSED), result)
    }

    @Test
    fun `une session expirée se rouvre avec ses saisies`() {
        signIn()
        addPlace()
        expire()
        assertEquals(Session.SignedOut(isExpired = true), session())

        assertEquals(SessionResult.Done, signIn())

        assertTrue(session() is Session.InCrew)
        assertEquals(1, runBlocking { phone.database.outbox().count() })
    }

    @Test
    fun `un autre compte ne prend pas les saisies en attente`() {
        signIn()
        addPlace()
        expire()

        val answers = signInAsOther()

        assertEquals(SessionResult.Failed(SessionError.OTHER_ACCOUNT_PENDING), answers)
        assertEquals("DELETE /auth/session", phone.receivedRequests().last())
        assertNull(runBlocking { phone.tokens.current() })
    }

    private fun signInAsOther(): SessionResult {
        phone.answer(200, """{"token":"autre","user":{"id":"u9","name":"Zoé","email":"","avatarUrl":null}}""")
        phone.answer(404, NO_CREW)
        phone.answer(204)
        return runBlocking { repository.signIn("google") }
    }

    @Test
    fun `la déconnexion attend l'envoi des saisies, puis efface tout`() {
        signIn()
        addPlace()
        assertEquals(SessionResult.Failed(SessionError.ENTRIES_PENDING), runBlocking { repository.signOut() })
        assertTrue(session() is Session.InCrew)

        runBlocking { phone.database.outbox().remove(1) }
        phone.answer(204)
        assertEquals(SessionResult.Done, runBlocking { repository.signOut() })

        assertEquals(Session.SignedOut(), session())
        assertTrue(runBlocking { phone.database.places().observePlaces().first() }.isEmpty())
    }

    @Test
    fun `quitter la bande envoie d'abord les saisies, puis oublie ses repas`() {
        signIn()
        addPlace()
        phone.receivedRequests()
        val lists = mapOf("meals" to listOf(mealJson("m1")))
        phone.answer(200, PageJson("k1", lists = lists).toString())
        phone.answer(201, """{"data":${placeJson("p1", "Un")}}""")
        phone.answer(204)

        assertEquals(SessionResult.Done, runBlocking { repository.leaveCrew() })

        assertEquals(
            listOf("GET /sync", "POST /places", "DELETE /crews/current/membership"),
            phone.receivedRequests()
        )
        assertEquals(Session.WithoutCrew, session())
        assertTrue(runBlocking { phone.database.meals().observeMemories().first() }.isEmpty())
    }

    @Test
    fun `sans réseau, on ne quitte pas la bande avec des saisies en attente`() {
        signIn()
        addPlace()
        phone.receivedRequests()
        phone.answer(503)

        assertEquals(SessionResult.Failed(SessionError.ENTRIES_PENDING), runBlocking { repository.leaveCrew() })

        assertEquals(listOf("GET /sync"), phone.receivedRequests())
        assertTrue(session() is Session.InCrew)
    }

    private fun keepUnfinishedRating() = runBlocking {
        phone.database.outbox().add(
            OutboxEntity("c1", EntryKind.RATE_MEAL, "m1", body = "{}", parentId = "m1", isReady = false)
        )
    }

    private fun unfinishedCount() = runBlocking { phone.database.outbox().count(isReady = false) }

    @Test
    fun `une note incomplète retient la déconnexion, puis se perd si on l'accepte`() {
        signIn()
        keepUnfinishedRating()
        phone.receivedRequests()

        assertEquals(SessionResult.Failed(SessionError.UNFINISHED_RATING), runBlocking { repository.signOut() })
        assertTrue(phone.receivedRequests().isEmpty())
        assertEquals(1, unfinishedCount())

        phone.answer(204)
        assertEquals(SessionResult.Done, runBlocking { repository.signOut(losesRatings = true) })
        assertEquals(0, unfinishedCount())
    }

    @Test
    fun `une note incomplète retient aussi le départ de la bande`() {
        signIn()
        keepUnfinishedRating()
        phone.receivedRequests()

        assertEquals(SessionResult.Failed(SessionError.UNFINISHED_RATING), runBlocking { repository.leaveCrew() })
        assertTrue(phone.receivedRequests().isEmpty())
        assertTrue(session() is Session.InCrew)

        phone.answer(204)
        assertEquals(SessionResult.Done, runBlocking { repository.leaveCrew(losesRatings = true) })
        assertEquals(0, unfinishedCount())
    }

    @Test
    fun `une création sans réponse se rejoue avec le même identifiant`() {
        signIn(crew = null)
        val name = checkNotNull(CrewName.parse("Bande"))
        phone.answer(503)
        assertEquals(
            SessionResult.Failed(SessionError.SERVICE_UNAVAILABLE),
            runBlocking { repository.createCrew(name) }
        )
        phone.answer(200, """{"data":${crewJson()}}""")
        assertEquals(SessionResult.Done, runBlocking { repository.createCrew(name) })

        repeat(2) { phone.server.takeRequest() }
        assertEquals(phone.server.takeRequest().body, phone.server.takeRequest().body)
        assertTrue(session() is Session.InCrew)
    }
}

package mg.beef.app.feature.session.data

import android.app.Application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.crewJson
import mg.beef.app.core.data.placeJson
import mg.beef.app.feature.meal.data.RoomMealDraftRepository
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.place.data.RoomPlaceRepository
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.domain.SessionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Supprimer le compte ne perd aucune saisie sans le dire, et ne se croit fait que s'il l'est. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class AccountDeletionTest {
    @get:Rule
    val phone = ServerRule()
    private val repository by lazy {
        val synchronizer = phone.synchronizer { 0 }
        AccountRepository(
            phone.api,
            phone.tokens,
            AccountStore(phone.database, phone.photos),
            phone.scheduler,
            { synchronizer.run() },
            { }
        )
    }
    private val mealDrafts by lazy { RoomMealDraftRepository(phone.database, phone.photos, phone.scheduler) { 0 } }

    @Before
    fun signIn() {
        phone.answer(200, """{"token":"jeton","user":{"id":"$USER_ID","name":"Ana","email":"","avatarUrl":null}}""")
        phone.answer(200, """{"data":${crewJson()}}""")
        assertEquals(SessionResult.Done, runBlocking { repository.signIn("google") })
    }

    private fun session() = runBlocking { repository.session.first() }

    private fun addPlace() = runBlocking {
        RoomPlaceRepository(phone.database, phone.scheduler, Dispatchers.Default)
            .add(Place("p1", "Un", PlaceType.BAR, CityArea.center))
    }

    @Test
    fun `supprimer le compte envoie d'abord les saisies, puis efface tout`() {
        addPlace()
        phone.receivedRequests()
        phone.answer(200, PageJson("k1").toString())
        phone.answer(201, """{"data":${placeJson("p1", "Un")}}""")
        phone.answer(204)

        assertEquals(SessionResult.Done, runBlocking { repository.deleteAccount() })

        assertEquals(listOf("GET /sync", "POST /places", "DELETE /profile"), phone.receivedRequests())
        assertEquals(Session.SignedOut(), session())
        runBlocking {
            assertNull(phone.tokens.current())
            assertTrue(phone.database.places().observePlaces().first().isEmpty())
        }
    }

    @Test
    fun `sans réseau ou avec un repas commencé, le compte reste entier`() {
        addPlace()
        phone.receivedRequests()
        phone.answer(503)
        assertEquals(SessionResult.Failed(SessionError.ENTRIES_PENDING), runBlocking { repository.deleteAccount() })

        runBlocking { phone.database.outbox().remove(1) }
        runBlocking { mealDrafts.save(MealDraft("m1", USER_ID, eatenAt = 1, placeId = "p1")) }
        assertEquals(SessionResult.Failed(SessionError.UNFINISHED_ENTRY), runBlocking { repository.deleteAccount() })

        assertEquals(listOf("GET /sync"), phone.receivedRequests())
        assertTrue(session() is Session.InCrew)
        assertEquals("m1", runBlocking { mealDrafts.load() }?.id)
    }

    @Test
    fun `une suppression dont la réponse s'est perdue se termine au deuxième essai`() {
        phone.answer(503)
        assertEquals(
            SessionResult.Failed(SessionError.SERVICE_UNAVAILABLE),
            runBlocking { repository.deleteAccount() }
        )
        assertTrue("Le compte existe peut-être encore", session() is Session.InCrew)

        phone.answer(401, """{"code":"unauthenticated","message":""}""")
        assertEquals(SessionResult.Done, runBlocking { repository.deleteAccount() })
        assertEquals(Session.SignedOut(), session())
    }

    @Test
    fun `une session fermée par le serveur n'est pas prise pour un compte supprimé`() {
        phone.answer(401, """{"code":"unauthenticated","message":""}""")

        assertTrue(runBlocking { repository.deleteAccount() } is SessionResult.Failed)
        assertEquals(Session.SignedOut(isExpired = true), session())
    }
}

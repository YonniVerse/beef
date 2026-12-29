package mg.beef.app.core.sync

import android.app.Application
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.crewJson
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.dishJson
import mg.beef.app.core.data.goalJson
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.placeJson
import mg.beef.app.core.domain.RefusalReason
import mg.beef.app.feature.place.data.RoomPlaceRepository
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceContact
import mg.beef.app.feature.place.domain.PlaceType
import mockwebserver3.MockResponse
import mockwebserver3.SocketEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Ce que renvoie un hébergeur ou un relais à la place de notre API. */
private const val HOST_PAGE = "<!DOCTYPE html><html><body>Service en cours de déploiement</body></html>"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class SynchronizerTest {
    @get:Rule
    val phone = ServerRule()
    private var now = 1_000_000L
    private val places by lazy { RoomPlaceRepository(phone.database, phone.scheduler, Dispatchers.Default) }
    private val synchronizer by lazy { phone.synchronizer { now } }

    @Before
    fun signIn() = runBlocking {
        phone.database.syncState().save(SyncStateEntity(USER_ID))
        phone.tokens.save("jeton")
    }

    private fun answerPage(page: PageJson) = phone.answer(200, page.toString())

    private fun sync() = runBlocking { synchronizer.run() }

    private fun placeNames() = runBlocking { places.places.first().map { it.name }.sorted() }

    private fun pendingCount() = runBlocking { phone.database.outbox().count() }

    private fun addPlace(name: String) = runBlocking {
        places.add(Place("id-$name", name, PlaceType.BAR, CityArea.center))
    }

    /** Un premier passage, pour que la bande soit connue. */
    private fun receiveCrew(crewId: String = "c1") {
        answerPage(PageJson("k0", crew = crewJson(crewId)))
        assertEquals(SyncOutcome.DONE, sync())
        phone.receivedRequests()
    }

    @Test
    fun `une coupure au milieu d'une page reprend à cette page, sans rien perdre ni doubler`() {
        answerPage(PageJson("k1", hasMore = true, lists = mapOf("places" to listOf(placeJson("p1")))))
        val secondPage = PageJson("k2", lists = mapOf("places" to listOf(placeJson("p2")))).toString()
        val cut = MockResponse.Builder().body(secondPage).onResponseBody(SocketEffect.CloseSocket()).build()
        phone.server.enqueue(cut)

        assertEquals(SyncOutcome.RETRY_LATER, sync())
        assertEquals(listOf("p1"), placeNames())

        phone.answer(200, secondPage)
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(listOf("p1", "p2"), placeNames())
        phone.server.takeRequest()
        phone.server.takeRequest()
        assertEquals("k1", phone.server.takeRequest().url.queryParameter("cursor"))
    }

    @Test
    fun `un repas arrive avec ses frais, ses notes visibles et ses photos`() {
        val lists = mapOf(
            "places" to listOf(placeJson("p1")),
            "menuItems" to listOf(dishJson("d1", "Reine", isRetired = true)),
            "meals" to listOf(mealJson("m1", photoIds = listOf("f1", "f2")))
        )
        answerPage(PageJson("k1", lists = lists))
        sync()

        val place = runBlocking { places.places.first().single() }
        assertTrue(place.servesPizza && place.dishes.single().isTasted)
        assertEquals(4.0, place.dishes.single().rating ?: 0.0, 0.0)
        assertEquals("https://x/f1", place.photo)

        answerPage(PageJson("k2", deletedPhotoIds = listOf("f1")))
        sync()

        val memory = runBlocking { phone.database.meals().memories().single() }
        assertEquals(listOf("f2"), memory.photos.map { it.id })
        assertEquals(25 to 1000L, memory.meal.waitMinutes to memory.meal.packagingFee)
        assertEquals(listOf("Ana", "Ben"), memory.participants.map { it.name })
    }

    @Test
    fun `les infos de l'administration arrivent, et la photo passe devant celle des repas`() {
        val facts = """"phone":"032 00","openingHours":"Lundi\nMardi","isClosed":true,"photoUrl":"https://x/g",
            "photoThumbnailUrl":"https://x/v","photoCredit":"Ana","""
        val lists = mapOf(
            "places" to listOf(placeJson("p1").replaceFirst("{", "{$facts")),
            "meals" to listOf(mealJson("m1", photoIds = listOf("f1")))
        )
        answerPage(PageJson("k1", lists = lists))
        sync()

        val place = runBlocking { places.places.first().single() }
        assertEquals(PlaceContact("032 00", "Lundi\nMardi"), place.contact)
        assertEquals("https://x/v" to "https://x/g", place.photo to place.largePhoto)
        assertEquals("Ana" to true, place.photoCredit to place.isClosed)
        assertEquals(
            "Les anciens repas restent",
            1,
            runBlocking { phone.database.meals().memories() }.size
        )
    }

    @Test
    fun `les objectifs et les favoris reçus remplacent les précédents`() {
        val favorite = """{"userId":"$USER_ID","placeIds":["p1","p2"]}"""
        answerPage(PageJson("k1", lists = mapOf("goals" to listOf(goalJson("g1")), "favorites" to listOf(favorite))))
        sync()
        assertEquals(listOf("g1", "p1", "p2"), column("SELECT id FROM goals") + column("SELECT placeId FROM favorites"))

        answerPage(PageJson("k2", lists = mapOf("goals" to listOf(goalJson("g2")))))
        sync()
        assertEquals(listOf("g2"), column("SELECT id FROM goals") + column("SELECT placeId FROM favorites"))
    }

    private fun column(query: String): List<String> = phone.database.openHelper.readableDatabase.query(query).use {
        buildList { while (it.moveToNext()) add(it.getString(0)) }
    }

    @Test
    fun `un endroit ou un type inconnu est reçu sans rejoindre les restaurants`() {
        val received = listOf(placeJson("p1"), placeJson("p2", type = "spot"), placeJson("p3", type = "futur"))
        answerPage(PageJson("k1", lists = mapOf("places" to received)))

        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(listOf("p1"), placeNames())
        assertEquals(listOf("p1", "p2", "p3"), column("SELECT id FROM places ORDER BY id"))
        assertEquals(listOf("[\"Autre nom\"]"), column("SELECT DISTINCT aliases FROM places"))
    }

    @Test
    fun `une sortie annulée disparaît`() {
        val outing = """{"id":"s1","authorId":"u2","plannedAt":"2027-01-05T19:00:00+03:00","placeId":null,
            "mealId":null,"answers":[{"userId":"u2","answer":"present"}]}"""
        answerPage(PageJson("k1", lists = mapOf("outings" to listOf(outing))))
        sync()
        assertEquals(listOf("present"), column("SELECT answer FROM outing_answers"))

        answerPage(PageJson("k2", cancelledOutingIds = listOf("s1")))
        sync()
        assertEquals(0, runBlocking { phone.database.plans().openOutings() }.size)
        assertEquals(emptyList<String>(), column("SELECT answer FROM outing_answers"))
    }

    @Test
    fun `les saisies partent dans l'ordre et un envoi coupé se rejoue à l'identique`() {
        receiveCrew()
        addPlace("Un")
        addPlace("Deux")
        answerPage(PageJson("k1"))
        // Le serveur a bien reçu le lieu, mais sa réponse se perd en route.
        val lost = MockResponse.Builder().code(201).body("""{"data":${placeJson("id-Un", "Un")}}""")
        phone.server.enqueue(lost.onResponseBody(SocketEffect.CloseSocket()).build())
        assertEquals(SyncOutcome.RETRY_LATER, sync())
        assertEquals(2, pendingCount())

        answerPage(PageJson("k2"))
        phone.answer(200, """{"data":${placeJson("id-Un", "Un")}}""")
        phone.answer(201, """{"data":${placeJson("id-Deux", "Deux")}}""")
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(0, pendingCount())
        val bodies = generateSequence { phone.server.takeRequest(0, TimeUnit.SECONDS) }
            .filter { it.method == "POST" }.map { it.body?.utf8().orEmpty() }.toList()
        assertEquals(bodies[0], bodies[1])
        assertTrue("id-Un" in bodies[1] && "id-Deux" in bodies[2])
    }

    @Test
    fun `un 401 garde les saisies et ferme la session`() {
        receiveCrew()
        addPlace("Un")
        phone.answer(401, """{"code":"unauthenticated","message":""}""")

        assertEquals(SyncOutcome.SIGNED_OUT, sync())

        assertEquals(1, pendingCount())
        assertEquals(listOf("Un"), placeNames())
        assertNull(runBlocking { phone.tokens.current() })
    }

    @Test
    fun `un 429 garde la saisie et rien ne part avant Retry-After`() {
        receiveCrew()
        addPlace("Un")
        answerPage(PageJson("k1"))
        phone.answer(429, """{"code":"too_many_attempts","message":""}""", "Retry-After" to "60")
        assertEquals(SyncOutcome.RETRY_LATER, sync())
        phone.receivedRequests()

        now += 59_000
        assertEquals(SyncOutcome.RETRY_LATER, sync())
        assertTrue(phone.receivedRequests().isEmpty())

        now += 1_000
        answerPage(PageJson("k2"))
        phone.answer(201, """{"data":${placeJson("id-Un", "Un")}}""")
        assertEquals(SyncOutcome.DONE, sync())
        assertEquals(listOf("GET /sync", "POST /places"), phone.receivedRequests())
    }

    /** Envoie un lieu, reçoit cette réponse, et vérifie que le lieu attend toujours. */
    private fun assertEntrySurvives(code: Int, body: String) {
        receiveCrew()
        addPlace("Un")
        answerPage(PageJson("k1"))
        phone.answer(code, body)

        assertEquals(SyncOutcome.RETRY_LATER, sync())

        assertEquals(1, pendingCount())
        assertEquals(listOf("Un"), placeNames())
        assertNull(runBlocking { places.refusal.first() })
        assertEquals("jeton", runBlocking { phone.tokens.current() })

        answerPage(PageJson("k2"))
        phone.answer(201, """{"data":${placeJson("id-Un", "Un")}}""")
        assertEquals(SyncOutcome.DONE, sync())
        assertEquals(0, pendingCount())
    }

    @Test
    fun `une page 404 de l'hébergeur ne retire pas la saisie`() = assertEntrySurvives(404, HOST_PAGE)

    @Test
    fun `un 403 sans corps ne retire pas la saisie`() = assertEntrySurvives(403, "")

    @Test
    fun `un 404 en JSON sans code ne retire pas la saisie`() =
        assertEntrySurvives(404, """{"message":"The route could not be found."}""")

    @Test
    fun `un 401 d'un intermédiaire ne ferme pas la session`() = assertEntrySurvives(401, HOST_PAGE)

    @Test
    fun `une réussite qui ne vient pas de l'API ne retire pas la saisie`() = assertEntrySurvives(200, HOST_PAGE)

    @Test
    fun `une réussite sans corps ne retire pas la saisie`() = assertEntrySurvives(200, "")

    @Test
    fun `une saisie invalide selon le contrat est un refus définitif`() {
        receiveCrew()
        addPlace("Un")
        answerPage(PageJson("k1"))
        phone.answer(422, """{"message":"Invalide","errors":{"name":["Trop long"]}}""")

        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(0, pendingCount())
        assertEquals("Un", runBlocking { places.refusal.first() }?.label)
    }

    @Test
    fun `un refus retire le lieu, prévient la personne et laisse partir la suite`() {
        receiveCrew()
        addPlace("Doublon")
        addPlace("Neuf")
        answerPage(PageJson("k1"))
        phone.answer(409, """{"code":"place_already_exists","message":"","placeId":"p1"}""")
        phone.answer(201, """{"data":${placeJson("id-Neuf", "Neuf")}}""")

        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(listOf("Neuf"), placeNames())
        val refusal = runBlocking { places.refusal.first() }
        assertEquals("Doublon" to RefusalReason.DUPLICATE, refusal?.label to refusal?.reason)
    }

    @Test
    fun `un changement de bande efface l'ancienne et n'envoie pas ses saisies`() {
        answerPage(
            PageJson("k0", lists = mapOf("places" to listOf(placeJson("p1")), "meals" to listOf(mealJson("m1"))))
        )
        sync()
        addPlace("Un")
        phone.receivedRequests()
        answerPage(
            PageJson("k1", reset = true, crew = crewJson("c2"), lists = mapOf("places" to listOf(placeJson("p2"))))
        )

        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(listOf("GET /sync"), phone.receivedRequests())
        assertEquals(listOf("p2"), placeNames())
        assertTrue(column("SELECT id FROM meals").isEmpty())
        assertEquals(0, pendingCount())
    }

    @Test
    fun `retiré du groupe, le téléphone n'en garde ni les repas ni les saisies`() {
        answerPage(PageJson("k0", lists = mapOf("meals" to listOf(mealJson("m1")))))
        sync()
        addPlace("Un")
        phone.receivedRequests()
        answerPage(PageJson("k1", reset = true, crew = null))

        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(listOf("GET /sync"), phone.receivedRequests())
        assertTrue(column("SELECT id FROM crews").isEmpty())
        assertTrue(column("SELECT id FROM meals").isEmpty())
        assertEquals(0, pendingCount())
    }

    @Test
    fun `un curseur refusé fait tout recevoir de nouveau, sans perdre les saisies`() {
        answerPage(PageJson("k0", lists = mapOf("places" to listOf(placeJson("disparu")))))
        sync()
        addPlace("Un")
        phone.answer(422, """{"code":"invalid_cursor","message":""}""")
        answerPage(PageJson("k1", lists = mapOf("places" to listOf(placeJson("p1")))))
        phone.answer(503)

        assertEquals(SyncOutcome.RETRY_LATER, sync())

        assertEquals(listOf("Un", "p1"), placeNames())
        assertEquals(1, pendingCount())
    }
}

package mg.beef.app.feature.place

import android.app.Application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.dishJson
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.placeJson
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.place.data.RoomPlaceRepository
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceOrigin
import mg.beef.app.feature.place.domain.PlaceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Étiquettes de la communauté, lieux masqués et correction d'un lieu ajouté ici. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class CommunityPlaceTest {
    @get:Rule
    val phone = ServerRule()
    private val places by lazy { RoomPlaceRepository(phone.database, phone.scheduler, Dispatchers.Unconfined) }
    private val synchronizer by lazy { phone.synchronizer { 0 } }
    private val added = Place("p1", "Un", PlaceType.CAFE, GeoPoint(49.29, -12.28))

    @Before
    fun signIn() = runBlocking {
        phone.database.syncState().save(SyncStateEntity(USER_ID))
        phone.tokens.save("jeton")
        answerPage()
        sync()
        phone.receivedRequests()
        Unit
    }

    private fun answerPage(vararg lists: Pair<String, List<String>>) =
        phone.answer(200, PageJson("k", lists = lists.toMap()).toString())

    private fun sync() = assertEquals(SyncOutcome.DONE, runBlocking { synchronizer.run() })

    private fun place(id: String = "p1") = runBlocking { places.places.first().single { it.id == id } }

    private fun refusal() = runBlocking { phone.database.syncState().observeFirstRefusal().first() }

    /** Ajouté ici, puis reçu par le serveur. */
    private fun addAndSend() {
        runBlocking { places.add(added) }
        answerPage()
        phone.answer(201, """{"data":${placeJson("p1", "Un", "cafe", MINE)}}""")
        sync()
        phone.receivedRequests()
    }

    private fun rename(name: String) = runBlocking { place().let { places.correct(it, it.copy(name = name)) } }

    @Test
    fun `les étiquettes reçues se gardent, sans dire qui a ajouté le lieu`() {
        val pending = """"isFromCommunity":true,"isPending":true"""
        val verified = """"isFromCommunity":true,"isVerified":true"""
        answerPage("places" to listOf(placeJson("p1", flags = pending), placeJson("p2", flags = verified)))
        sync()

        assertEquals(PlaceOrigin(isFromCommunity = true, isPending = true), place("p1").origin)
        assertEquals(PlaceOrigin(isFromCommunity = true, isVerified = true), place("p2").origin)
        assertFalse(place("p1").origin.canBeCorrected)
    }

    @Test
    fun `le serveur dit quels lieux sont à moi, même ajoutés depuis un autre téléphone`() {
        val mine = "$MINE,\"isPending\":true"
        answerPage(
            "places" to listOf(placeJson("p1", flags = mine), placeJson("p2", flags = "$MINE,\"isVerified\":true"))
        )
        sync()

        assertTrue(place("p1").origin.canBeCorrected)
        assertFalse("Vérifié, il ne se modifie plus", place("p2").origin.canBeCorrected)
    }

    @Test
    fun `un ajout refusé emporte sa correction`() {
        runBlocking { places.add(added) }
        rename("Deux")
        answerPage()
        phone.answer(422, """{"code":"place_out_of_city","message":""}""")
        sync()

        assertEquals(listOf("GET /sync", "POST /places"), phone.receivedRequests())
        assertEquals("place_out_of_city", refusal()?.code)
        assertEquals(0, runBlocking { phone.database.outbox().count() })
    }

    @Test
    fun `la date du prix arrive avec le plat`() {
        val dish = dishJson("d1").dropLast(1) + ""","isFromCommunity":true,"priceChangedAt":"2026-12-03T10:00:00Z"}"""
        answerPage("places" to listOf(placeJson("p1")), "menuItems" to listOf(dish, dishJson("d2")))
        sync()

        assertEquals(listOf(1_796_292_000_000, null), place().dishes.map { it.priceChangedAt })
    }

    @Test
    fun `un lieu masqué se signale et son ancien repas garde son nom`() {
        val hidden = """"isHidden":true"""
        answerPage(
            "places" to listOf(placeJson("p1", "Un", flags = hidden), placeJson("s1", type = "spot", flags = hidden)),
            "menuItems" to listOf(dishJson("d1")),
            "meals" to listOf(mealJson("m1"))
        )
        sync()

        assertTrue(place().isHidden)
        assertTrue(runBlocking { places.spots.first() }.isEmpty())
        assertEquals("Un", runBlocking { phone.database.mealPages().details("m1") }?.placeName)
    }

    @Test
    fun `le lieu ajouté ici se corrige, et seul ce qui a changé part`() {
        addAndSend()
        assertTrue(place().origin.canBeCorrected)

        rename("Deux")
        assertEquals("Deux", place().name)
        answerPage("places" to listOf(placeJson("p1", "Un", "cafe", MINE)))
        phone.answer(503)
        runBlocking { synchronizer.run() }
        assertEquals("La réception n'écrase pas ce qui attend", "Deux", place().name)
        repeat(2) { phone.server.takeRequest() }

        answerPage()
        phone.answer(200, """{"data":${placeJson("p1", "Deux", "cafe", MINE)}}""")
        sync()
        phone.server.takeRequest()
        val sent = phone.server.takeRequest()
        assertEquals("PATCH" to """{"name":"Deux"}""", sent.method to sent.body?.utf8())
        assertEquals("Deux", place().name)
    }

    @Test
    fun `une adresse vidée part nulle`() {
        addAndSend()
        runBlocking { places.correct(place().copy(address = "Rue Colbert"), place().copy(address = null)) }

        assertEquals("""{"address":null}""", runBlocking { phone.database.outbox().next() }?.body)
    }

    @Test
    fun `un refus rend le nom d'avant, et un lieu qui n'est pas à moi ne se propose plus`() {
        addAndSend()
        rename("Deux")
        answerPage("places" to listOf(placeJson("p1", "Un", "cafe", COMMUNITY)))
        phone.answer(403, """{"code":"not_place_author","message":""}""")
        sync()

        assertEquals("Un" to false, place().name to place().origin.canBeCorrected)
        assertEquals("Un" to "not_place_author", refusal()?.run { label to code })
    }

    @Test
    fun `un lieu vérifié entre-temps ne se corrige plus`() {
        addAndSend()
        rename("Deux")
        answerPage("places" to listOf(placeJson("p1", "Un", "cafe", "$MINE,\"isVerified\":true")))
        phone.answer(409, """{"code":"place_verified","message":""}""")
        sync()

        assertEquals("Un" to false, place().name to place().origin.canBeCorrected)
        assertEquals("place_verified", refusal()?.code)
    }

    @Test
    fun `un doublon remplacé par le lieu du serveur n'est pas à moi`() {
        runBlocking { places.add(added.copy(id = "local")) }
        answerPage("places" to listOf(placeJson("p1", flags = COMMUNITY)))
        phone.answer(409, """{"code":"place_already_exists","message":"","placeId":"p1"}""")
        sync()

        assertFalse(place().origin.canBeCorrected)
        assertNull(runBlocking { places.places.first().find { it.id == "local" } })
    }
}

private const val COMMUNITY = """"isFromCommunity":true"""
private const val MINE = """"isFromCommunity":true,"isMine":true"""

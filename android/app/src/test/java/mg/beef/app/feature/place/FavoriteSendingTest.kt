package mg.beef.app.feature.place

import android.app.Application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.placeJson
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.place.data.RoomPlaceRepository
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.domain.Usual
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val BEN_LIKES = """{"userId":"u2","placeIds":["p1"]}"""
private const val ANA_LIKES = """{"userId":"$USER_ID","placeIds":["p1"]}"""

/** Mes favoris se voient tout de suite, partent par la file et résistent à la liste complète du serveur. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class FavoriteSendingTest {
    @get:Rule
    val phone = ServerRule()
    private val places by lazy { RoomPlaceRepository(phone.database, phone.scheduler, Dispatchers.Unconfined) }
    private val synchronizer by lazy { phone.synchronizer { 0 } }

    @Before
    fun receivePlace() {
        runBlocking {
            phone.database.syncState().save(SyncStateEntity(USER_ID))
            phone.tokens.save("jeton")
        }
        receive(BEN_LIKES, "places" to listOf(placeJson("p1")))
        phone.receivedRequests()
    }

    private fun answerPage(favorite: String, vararg lists: Pair<String, List<String>>) =
        phone.answer(200, PageJson("k", lists = lists.toMap() + ("favorites" to listOf(favorite))).toString())

    private fun receive(favorite: String, vararg lists: Pair<String, List<String>>) {
        answerPage(favorite, *lists)
        assertEquals(SyncOutcome.DONE, sync())
    }

    private fun sync() = runBlocking { synchronizer.run() }

    private fun like(isFavorite: Boolean) = runBlocking { places.setFavorite("p1", isFavorite) }

    private fun fans() = runBlocking { places.places.first().single { it.id == "p1" }.fanIds.toSet() }

    @Test
    fun `mon favori survit à une réception, puis reste une fois envoyé`() {
        like(true)
        assertEquals(setOf("u2", USER_ID), fans())
        answerPage(BEN_LIKES)
        phone.answer(503)
        assertEquals(SyncOutcome.RETRY_LATER, sync())
        assertEquals(setOf("u2", USER_ID), fans())

        phone.receivedRequests()
        answerPage(BEN_LIKES)
        phone.answer(204)
        assertEquals(SyncOutcome.DONE, sync())
        assertEquals(listOf("GET /sync", "PUT /places/p1/favorite"), phone.receivedRequests())
        assertEquals(setOf("u2", USER_ID), fans())
    }

    @Test
    fun `changer d'avis n'envoie que le dernier choix`() {
        receive(ANA_LIKES)
        phone.receivedRequests()
        like(true)
        like(false)
        assertTrue(fans().isEmpty())

        answerPage(ANA_LIKES)
        phone.answer(204)
        assertEquals(SyncOutcome.DONE, sync())
        assertEquals(listOf("GET /sync", "DELETE /places/p1/favorite"), phone.receivedRequests())
        assertTrue(fans().isEmpty())
    }

    @Test
    fun `un favori refusé s'efface et le dit`() {
        like(true)
        answerPage(BEN_LIKES)
        phone.answer(409, """{"code":"favorite_limit_reached","message":""}""")
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(setOf("u2"), fans())
        val refusal = runBlocking { phone.database.syncState().observeFirstRefusal().first() }
        assertEquals("p1" to "favorite_limit_reached", refusal?.run { label to code })
    }

    @Test
    fun `le favori d'un lieu ajouté hors ligne suit celui que le serveur avait déjà`() {
        runBlocking {
            places.add(Place("local", "Doublon", PlaceType.CAFE, GeoPoint(49.29, -12.28)))
            places.setFavorite("local", isFavorite = true)
        }
        answerPage(BEN_LIKES)
        phone.answer(409, """{"code":"place_already_exists","message":"","placeId":"p1"}""")
        phone.answer(204)
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals("PUT /places/p1/favorite", phone.receivedRequests().last())
        assertEquals(setOf("u2", USER_ID), fans())
    }

    @Test
    fun `l'attente et les frais habituels viennent des repas reçus`() {
        receive(BEN_LIKES, "meals" to listOf(mealJson("m1"), mealJson("m2")))
        val usual = runBlocking { places.places.first().single { it.id == "p1" }.usual }
        assertEquals(Usual(25, 2) to Usual(1000, 2), usual.wait to usual.packaging)
    }
}

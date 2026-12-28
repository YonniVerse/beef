package mg.beef.app.feature.meal

import android.app.Application
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.dishJson
import mg.beef.app.core.data.line
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.placeJson
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.meal.data.RoomMealDraftRepository
import mg.beef.app.feature.meal.data.RoomMealRepository
import mg.beef.app.feature.meal.domain.Criterion
import mg.beef.app.feature.meal.domain.DishChoice
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealRating
import mg.beef.app.feature.meal.domain.MealStage
import mg.beef.app.feature.menu.data.RoomMenuRepository
import mg.beef.app.feature.menu.domain.Dish
import mockwebserver3.RecordedRequest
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

private const val RECEIPT = """{"public_id":"beef/m1/x","version":7,"format":"webp","signature":"s","existing":false}"""
private const val PHOTO =
    """{"data":{"id":"f-serveur","authorId":"u1","thumbnailUrl":"https://x/f","url":"https://x/o"}}"""

/** Du brouillon à la note, d'abord sans réseau, puis contre un serveur simulé. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class MealSendingTest {
    @get:Rule
    val phone = ServerRule()
    private val drafts by lazy { RoomMealDraftRepository(phone.database, phone.photos, phone.scheduler) { 0 } }
    private val meals by lazy {
        RoomMealRepository(phone.database, phone.entryApi.meals, phone.photos, phone.scheduler)
    }
    private val menu by lazy { RoomMenuRepository(phone.database, phone.scheduler) }
    private val synchronizer by lazy { phone.synchronizer { 0 } }
    private val draft = MealDraft("m1", USER_ID, eatenAt = 1_000_000, placeId = "p1", provenPlaceId = "p1")
        .togglePerson("u2")
        .withShare(USER_ID, listOf(DishChoice("d1")))

    @Before
    fun receivePlace() {
        runBlocking {
            phone.database.syncState().save(SyncStateEntity(USER_ID))
            phone.tokens.save("jeton")
        }
        answerPage("k0", mapOf("places" to listOf(placeJson("p1")), "menuItems" to listOf(dishJson("d1"))))
        assertEquals(SyncOutcome.DONE, sync())
        requests()
    }

    private fun answerPage(cursor: String, lists: Map<String, List<String>> = emptyMap()) =
        phone.answer(200, PageJson(cursor, lists = lists).toString())

    private fun sync() = runBlocking { synchronizer.run() }

    private fun requests(): List<RecordedRequest> =
        generateSequence { phone.server.takeRequest(0, TimeUnit.SECONDS) }.toList()

    private fun meal(id: String = "m1"): Meal? = runBlocking { meals.observe(id).first() }

    private fun pendingKinds() = runBlocking {
        generateSequence(phone.database.outbox().next()) { last ->
            runBlocking { phone.database.outbox().next(last.position) }
        }.map { it.kind }.toList()
    }

    private fun refusal() = runBlocking { phone.database.syncState().observeFirstRefusal().first() }

    private fun addPhotoFile(id: String) = phone.photos.fileOf(id).apply { parentFile?.mkdirs() }.writeText("jpeg")

    private fun rate(vararg tastes: Pair<String, Int> = arrayOf("d1" to 4)) = runBlocking {
        val scores = listOf(Criterion.QUANTITY, Criterion.PRICE, Criterion.AMBIANCE, Criterion.WELCOME).associateWith {
            3
        }
        meals.rate("m1", MealRating(USER_ID, tastes.toMap(), scores))
    }

    private fun answerTicket() = phone.answer(
        200,
        """{"data":{"uploadUrl":"${phone.server.url("/cloudinary")}","fields":{"api_key":"k"},"expiresAt":"x"}}"""
    )

    private fun answerMeal(code: Int) = phone.answer(code, """{"data":${mealJson("m1")}}""")

    @Test
    fun `plat, repas, photo et note partent dans l'ordre et le serveur remplace la copie locale`() {
        addPhotoFile("f1")
        runBlocking {
            menu.add("p1", Dish("d2", "Calzone"))
            drafts.record(
                draft.withShare(USER_ID, listOf(DishChoice("d1"), DishChoice("d2"))).copy(photoIds = listOf("f1"))
            )
        }
        rate("d1" to 4, "d2" to 5)
        assertFalse(checkNotNull(meal()).isSent)
        assertEquals(MealStage.WAITING, checkNotNull(meal()).stage)

        answerPage("k1")
        phone.answer(201, """{"data":[${dishJson("d2", "Calzone")}]}""")
        answerMeal(201)
        answerTicket()
        phone.answer(200, RECEIPT)
        phone.answer(201, PHOTO)
        phone.answer(200, """{"data":${mealJson("m1", photoIds = listOf("f-serveur"))}}""")
        assertEquals(SyncOutcome.DONE, sync())

        val sent = requests()
        assertEquals(
            listOf(
                "GET /sync",
                "POST /places/p1/menu-items",
                "POST /meals",
                "POST /meals/m1/photos/signature",
                "POST /cloudinary",
                "POST /meals/m1/photos",
                "PUT /meals/m1/rating"
            ),
            sent.map { it.line() }
        )
        assertNull(sent[4].headers["Authorization"])
        assertTrue(""""format":"webp"""" in sent[5].body?.utf8().orEmpty())
        assertTrue(""""price":null""" in sent[1].body?.utf8().orEmpty())
        val received = checkNotNull(meal())
        assertTrue(received.isSent && received.pendingRating == null)
        assertEquals(listOf("f-serveur" to true), received.photos.map { it.id to it.isSent })
    }

    @Test
    fun `une photo qui ne passe pas laisse partir la note, puis reprend sans se renvoyer`() {
        addPhotoFile("f1")
        runBlocking { drafts.record(draft.copy(photoIds = listOf("f1"))) }
        rate()
        answerPage("k1")
        answerMeal(201)
        answerTicket()
        phone.answer(200, RECEIPT)
        phone.answer(503)
        answerMeal(200)
        assertEquals(SyncOutcome.RETRY_LATER, sync())
        assertEquals(listOf(EntryKind.ADD_PHOTO), pendingKinds())
        requests()

        answerPage("k2")
        phone.answer(201, PHOTO)
        assertEquals(SyncOutcome.DONE, sync())
        assertEquals(listOf("GET /sync", "POST /meals/m1/photos"), requests().map { it.line() })
    }

    @Test
    fun `une autorisation expirée est redemandée, un refus de la neuve est définitif`() {
        addPhotoFile("f1")
        runBlocking { drafts.record(draft) }
        answerPage("k1")
        answerMeal(201)
        sync()
        runBlocking { meals.addPhotos("m1", listOf("f1")) }
        answerPage("k2")
        answerTicket()
        phone.answer(500)
        assertEquals(SyncOutcome.RETRY_LATER, sync())
        requests()

        answerPage("k3")
        phone.answer(400, """{"error":{"message":"Stale request"}}""")
        answerTicket()
        phone.answer(400, """{"error":{"message":"Invalid image"}}""")
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(
            listOf("GET /sync", "POST /cloudinary", "POST /meals/m1/photos/signature", "POST /cloudinary"),
            requests().map { it.line() }
        )
        assertEquals(
            EntryKind.ADD_PHOTO,
            runBlocking {
                phone.database.syncState().observeFirstRefusal().first()
            }?.kind
        )
    }

    @Test
    fun `un plat déjà ajouté par un autre ne fait pas perdre le repas`() {
        runBlocking {
            menu.add("p1", Dish("local", "Calzone"))
            drafts.record(draft.withShare(USER_ID, listOf(DishChoice("d1"), DishChoice("local"))))
        }
        answerPage("k1", mapOf("menuItems" to listOf(dishJson("serveur", "Calzone"))))
        phone.answer(409, """{"code":"menu_item_already_exists","message":"","menuItemId":"serveur"}""")
        phone.answer(503)
        assertEquals(SyncOutcome.RETRY_LATER, sync())

        val body = requests().last().body?.utf8().orEmpty()
        assertTrue("\"serveur\"" in body && "\"local\"" !in body)
        assertEquals(listOf("d1", "serveur"), checkNotNull(meal()).myDishes.map { it.id }.sorted())
        assertNull(refusal())
    }

    @Test
    fun `un repas refusé emporte sa note et ses photos, et le dit`() {
        runBlocking { drafts.record(draft.copy(photoIds = listOf("f1"))) }
        rate()
        answerPage("k1")
        phone.answer(422, """{"code":"invalid_participants","message":""}""")

        assertEquals(SyncOutcome.DONE, sync())

        assertNull(meal())
        assertTrue(pendingKinds().isEmpty())
        val refused = refusal()
        assertEquals(EntryKind.RECORD_MEAL to "p1", refused?.kind to refused?.label)
    }

    @Test
    fun `tout recevoir de nouveau garde le repas et le plat qui attendent`() {
        runBlocking {
            menu.add("p1", Dish("d2", "Calzone"))
            drafts.record(draft)
            phone.database.syncState().saveCursor(null)
        }
        answerPage("k1", mapOf("places" to listOf(placeJson("p1")), "menuItems" to listOf(dishJson("d1"))))
        phone.answer(503)
        assertEquals(SyncOutcome.RETRY_LATER, sync())

        assertEquals("d1", meal()?.myDishes?.single()?.id)
        assertEquals("Calzone", runBlocking { phone.database.menu().dish("d2") }?.name)
    }

    @Test
    fun `une note corrigée avant l'envoi ne part qu'une fois, et survit à la réception du repas`() {
        runBlocking { drafts.record(draft) }
        answerPage("k1")
        answerMeal(201)
        sync()
        requests()
        rate("d1" to 2)
        rate("d1" to 5)
        answerPage("k2", mapOf("meals" to listOf(mealJson("m1"))))
        phone.answer(503)
        sync()

        assertEquals(mapOf("d1" to 5), checkNotNull(meal()).myRating?.tastes)
        assertEquals(1, requests().count { it.method == "PUT" })
    }

    @Test
    fun `le brouillon reste jusqu'à l'enregistrement et la révélation ne se rejoue pas`() = runBlocking {
        drafts.save(draft)
        assertEquals(draft, drafts.load())
        drafts.record(draft)
        assertNull(drafts.load())

        assertFalse(checkNotNull(meal()).isRevealSeen)
        meals.markRevealSeen("m1")
        assertTrue(checkNotNull(meal()).isRevealSeen)
    }

    @Test
    fun `une correction n'envoie que ce qui change, et vide ce qui a été effacé`() {
        val before = Dish("d1", "d1", ingredients = "Ancien")
        runBlocking { menu.correct("p1", before, before.copy(ingredients = "", name = "Reine")) }
        answerPage("k1")
        phone.answer(200, """{"data":${dishJson("d1", "Reine")}}""")

        assertEquals(SyncOutcome.DONE, sync())

        val sent = requests().last()
        assertEquals("PATCH /menu-items/d1", sent.line())
        assertEquals("""{"name":"Reine","ingredients":null}""", sent.body?.utf8().orEmpty())
    }
}

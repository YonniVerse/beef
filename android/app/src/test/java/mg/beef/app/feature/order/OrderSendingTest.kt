package mg.beef.app.feature.order

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.api.toEpochMillis
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.orderJson
import mg.beef.app.core.data.placeJson
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.feature.meal.MealPhone
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.text
import mg.beef.app.feature.order.data.RoomOrderRepository
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.domain.toMealDraft
import mg.beef.app.feature.order.domain.withId
import mg.beef.app.feature.session.data.AccountStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val STARTED = "2026-12-12T19:00:00+03:00"
private const val SERVED = "2026-12-12T19:25:00+03:00"
private const val MINUTE = 60_000L

/** Le chrono se voit tout de suite, part par la file, et suit ce que le reste de la bande en fait. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class OrderSendingTest {
    @get:Rule
    val rule = ServerRule()
    private val phone by lazy { MealPhone(rule) }
    private val repository by lazy { RoomOrderRepository(rule.database, rule.scheduler) }
    private val startedAt = STARTED.toEpochMillis()

    @Before
    fun receivePlace() = phone.start()

    private fun orders(): List<Order> = runBlocking { repository.orders.first() }

    private fun order(): Order = orders().single()

    private fun start() = runBlocking { repository.start("p1", MealMode.TAKEAWAY, startedAt) }

    private fun answerOrder(json: String, code: Int = 200) = rule.answer(code, """{"data":$json}""")

    private fun receive(vararg orders: String) {
        phone.answerPage("orders" to orders.toList())
        phone.sync()
        phone.requests()
    }

    private fun lines() = rule.receivedRequests().filterNot { it == "GET /sync" }

    @Test
    fun `un départ hors ligne se voit tout de suite et part au retour du réseau`() {
        val id = start()

        assertEquals(startedAt to "p1", order().run { startedAt to placeName })
        assertTrue(order().isStartedHere)
        phone.answerPage()
        rule.answer(503)
        phone.sync()
        assertEquals(id, order().id)
        phone.requests()

        phone.answerPage()
        answerOrder(orderJson(id, authorId = USER_ID))
        phone.sync()

        val sent = phone.requests().last().text()
        assertTrue(sent, """"mode":"takeaway"""" in sent && """"placeId":"p1"""" in sent)
        assertEquals(id, order().id)
    }

    @Test
    fun `un double départ au même lieu ouvre le chrono déjà lancé`() {
        assertEquals(start(), start())
        assertEquals(1, orders().size)
    }

    @Test
    fun `deux départs réunis gardent un seul chrono, et l'arrêt suit`() {
        val id = start()
        runBlocking { repository.stop(id, startedAt + 25 * MINUTE) }
        phone.answerPage()
        answerOrder(orderJson("o9", startedAt = "2026-12-12T18:55:00+03:00"), code = 200)
        answerOrder(orderJson("o9", isStopped = true, stoppedAt = SERVED))
        phone.sync()

        assertEquals(listOf("POST /orders", "PUT /orders/o9/stop"), lines())
        assertEquals("o9", order().id)
        assertEquals("L'ancienne page retrouve la commande", order(), orders().withId(id))
        assertTrue("La notification reste sur ce téléphone", order().isStartedHere)
    }

    @Test
    fun `le chrono lancé par un autre se voit et s'arrête d'ici`() {
        receive(orderJson("o1"))
        assertEquals("Ben" to false, order().run { authorName to isStartedHere })

        runBlocking { repository.stop("o1", SERVED.toEpochMillis()) }

        assertEquals(25, order().waitMinutes)
        phone.answerPage("orders" to listOf(orderJson("o1")))
        rule.answer(503)
        phone.sync()
        assertTrue("Une réception ne relance pas le chrono", order().isStopped)
    }

    @Test
    fun `le premier arrêt gagne, sans erreur`() {
        receive(orderJson("o1"))
        runBlocking { repository.stop("o1", startedAt + 40 * MINUTE) }

        phone.answerPage("orders" to listOf(orderJson("o1", isStopped = true, stoppedAt = SERVED)))
        answerOrder(orderJson("o1", isStopped = true, stoppedAt = SERVED))
        phone.sync()

        assertEquals(25, order().waitMinutes)
        assertNull(phone.refusal())
    }

    @Test
    fun `arrêter une commande déjà notée ou abandonnée ne dit rien`() {
        listOf(409 to "order_closed", 404 to "order_not_found").forEach { (code, reason) ->
            receive(orderJson("o1"))
            runBlocking { repository.stop("o1", SERVED.toEpochMillis()) }
            phone.answerPage()
            phone.refuse(code, reason)
            phone.sync()

            assertTrue(orders().isEmpty())
            assertNull(phone.refusal())
        }
    }

    @Test
    fun `une durée oubliée part comme inconnue, jamais inventée`() {
        receive(orderJson("o1"))
        runBlocking { repository.stop("o1", stoppedAt = null) }

        assertTrue(order().isStopped)
        assertNull(order().waitMinutes)
        phone.answerPage()
        answerOrder(orderJson("o1", isStopped = true))
        phone.sync()
        assertEquals("""{"stoppedAt":null}""", phone.requests().last().text())
        assertNull(order().waitMinutes)
    }

    @Test
    fun `corriger n'envoie que l'heure changée`() {
        receive(orderJson("o1"))
        runBlocking { repository.correct("o1", startedAt = startedAt - 10 * MINUTE, stoppedAt = null) }

        assertEquals(startedAt - 10 * MINUTE, order().startedAt)
        assertFalse(order().isStopped)
        phone.answerPage()
        answerOrder(orderJson("o1", startedAt = "2026-12-12T18:50:00+03:00"))
        phone.sync()
        val request = phone.requests().last()
        assertEquals("PATCH", request.method)
        assertFalse("stoppedAt" in request.text())
    }

    @Test
    fun `abandonner retire le chrono partout, même s'il n'était pas encore parti`() {
        val id = start()
        runBlocking {
            repository.stop(id, SERVED.toEpochMillis())
            repository.abandon(id)
        }

        assertTrue(orders().isEmpty())
        phone.answerPage()
        answerOrder(orderJson(id, authorId = USER_ID))
        rule.answer(204)
        phone.sync()
        assertEquals(listOf("POST /orders", "DELETE /orders/$id"), lines())
        assertTrue(orders().isEmpty())
    }

    @Test
    fun `un chrono abandonné par un autre disparaît avec ce qui l'attendait`() {
        receive(orderJson("o1"))
        runBlocking { repository.stop("o1", SERVED.toEpochMillis()) }
        phone.answer(PageJson("k2", deletedOrderIds = listOf("o1")))
        phone.sync()

        assertTrue(orders().isEmpty())
        assertTrue(phone.waiting("o1").isEmpty())
    }

    @Test
    fun `un départ refusé s'efface et le dit`() {
        val id = start()
        runBlocking { repository.stop(id, SERVED.toEpochMillis()) }
        phone.answerPage()
        phone.refuse(422, "order_in_future")
        phone.sync()

        assertTrue(orders().isEmpty())
        assertEquals(EntryKind.START_ORDER to "p1", phone.refusal()?.run { kind to label })
        assertTrue(phone.waiting(id).isEmpty())
    }

    @Test
    fun `le repas part avec sa commande, qui disparaît aussitôt`() {
        receive(orderJson("o1", isStopped = true, stoppedAt = SERVED))
        val draft = order().toMealDraft("m1", USER_ID).togglePerson("u2").copy(provenPlaceId = "p1")
        runBlocking { phone.drafts.record(draft) }

        assertTrue(orders().isEmpty())
        phone.answerPage("orders" to listOf(orderJson("o1", isStopped = true, stoppedAt = SERVED)))
        phone.answerMeal(mealJson("m1"), code = 201)
        phone.sync()

        assertTrue(""""orderId":"o1"""" in phone.requests().last().text())
        assertTrue("Elle ne revient pas en attendant la réception suivante", orders().isEmpty())
    }

    @Test
    fun `chaque commande a son brouillon, et celui d'une commande disparue se reprend`() {
        receive(orderJson("o1", isStopped = true, stoppedAt = SERVED))
        val fromOrder = order().toMealDraft("m2", USER_ID)
        runBlocking {
            phone.drafts.save(phone.draft)
            phone.drafts.save(fromOrder)

            assertEquals("m1" to "m2", phone.drafts.load()?.id to phone.drafts.load("o1")?.id)
            phone.drafts.discard(phone.draft)
            assertNull(phone.drafts.load())
        }
        phone.answer(PageJson("k2", deletedOrderIds = listOf("o1")))
        phone.sync()

        assertEquals("m2", runBlocking { phone.drafts.load() }?.id)
    }

    @Test
    fun `un lieu et un mode corrigés dans le repas n'y changent rien, la commande part avec lui et disparaît`() {
        listOf(MealMode.DELIVERY, MealMode.ON_SITE).forEachIndexed { index, mode ->
            val served = orderJson("o$index", isStopped = true, stoppedAt = SERVED)
            phone.answerPage("places" to listOf(placeJson("p2", "Autre")), "orders" to listOf(served))
            phone.sync()
            phone.requests()
            val draft = order().toMealDraft("m$index", USER_ID).togglePerson("u2")
                .copy(placeId = "p2", mode = mode, photoIds = emptyList(), provenPlaceId = "p2")
            val proven = if (mode == MealMode.DELIVERY) draft.copy(photoIds = listOf("f1")) else draft
            runBlocking { phone.drafts.record(proven) }

            assertTrue("$mode, avant l'envoi", orders().isEmpty())
            phone.answerPage()
            phone.answerMeal(mealJson("m$index"), code = 201)
            phone.sync()

            val sent = phone.requests().first { it.method == "POST" }.text()
            assertTrue(sent, """"orderId":"o$index"""" in sent && """"placeId":"p2"""" in sent)
            assertTrue("$mode, après l'envoi", orders().isEmpty())
        }
    }

    @Test
    fun `plus proposée, une commande reste gardée, et son repas commencé se retrouve`() {
        receive(orderJson("o1", isStopped = true, stoppedAt = SERVED))
        runBlocking { phone.drafts.save(order().toMealDraft("m2", USER_ID)) }
        assertNull(runBlocking { phone.drafts.load() })

        phone.now = startedAt + 49 * 60 * MINUTE

        assertEquals("o1", runBlocking { phone.drafts.load() }?.orderId)
        assertEquals("Rien n'est effacé", 1, orders().size)
        phone.answerPage()
        phone.sync()
        assertEquals("Rien ne part", emptyList<String>(), lines())
    }

    @Test
    fun `un chrono oublié depuis plus de 48 heures ne retient pas un nouveau départ`() {
        val old = start()
        val fresh = runBlocking { repository.start("p1", MealMode.TAKEAWAY, startedAt + 49 * 60 * MINUTE) }

        assertNotEquals(old, fresh)
    }

    @Test
    fun `quitter le compte oublie les commandes`() {
        receive(orderJson("o1"))
        runBlocking { AccountStore(rule.database, rule.photos).close() }

        assertTrue(orders().isEmpty())
    }
}

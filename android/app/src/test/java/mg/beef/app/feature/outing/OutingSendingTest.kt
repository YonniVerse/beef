package mg.beef.app.feature.outing

import android.app.Application
import android.database.sqlite.SQLiteException
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.line
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.outingJson
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.meal.MealPhone
import mg.beef.app.feature.meal.text
import mg.beef.app.feature.outing.data.RoomOutingRepository
import mg.beef.app.feature.outing.domain.OutingAnswer
import mockwebserver3.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val LATER = 1_800_000_000_000L

/** Ce qu'on fait d'une sortie se voit tout de suite, part par la file et s'efface si le serveur refuse. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class OutingSendingTest {
    @get:Rule
    val rule = ServerRule()
    private val phone by lazy { MealPhone(rule) }
    private val outings by lazy { RoomOutingRepository(rule.database, rule.scheduler) }

    @Before
    fun receiveOuting() {
        phone.start()
        phone.answerPage("outings" to listOf(outingJson("s1", authorId = USER_ID)))
        phone.sync()
        phone.requests()
    }

    private fun planned() = runBlocking { outings.plannedOutings().first() }

    private fun answerOf(id: String = "s1") = planned().single { it.id == id }.answers[USER_ID]

    private fun sentLines() = phone.requests().map { it.line() }

    private fun refusalCode() = phone.refusal()?.run { kind to code }

    @Test
    fun `une écriture coupée ne perd pas la saisie d'avant et ne montre rien de faux`() {
        runBlocking { outings.answer("s1", OutingAnswer.MAYBE) }
        rule.database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER panne BEFORE INSERT ON outbox BEGIN SELECT RAISE(ABORT, 'panne'); END"
        )
        val before = planned()

        val actions: List<suspend () -> Unit> = listOf(
            { outings.answer("s1", OutingAnswer.PRESENT) },
            { outings.change("s1", LATER, null) },
            { outings.propose(LATER, "p1") },
            { outings.cancel("s1") }
        )
        actions.forEach { action -> assertThrows(SQLiteException::class.java) { runBlocking { action() } } }

        assertEquals(OutingAnswer.MAYBE, answerOf())
        assertEquals(before, planned())
    }

    @Test
    fun `ma réponse et mon changement survivent à une réception`() {
        runBlocking {
            outings.answer("s1", OutingAnswer.PRESENT)
            outings.change("s1", LATER, null)
        }
        val before = planned()
        phone.answerPage("outings" to listOf(outingJson("s1", USER_ID, answers = mapOf("u2" to "absent"))))
        rule.answer(503)
        assertEquals(SyncOutcome.RETRY_LATER, phone.sync())

        assertEquals(mapOf(USER_ID to OutingAnswer.PRESENT, "u2" to OutingAnswer.ABSENT), planned().single().answers)
        assertEquals(before.map { it.plannedAt to it.placeId }, planned().map { it.plannedAt to it.placeId })
    }

    @Test
    fun `un changement refusé rend tout de suite la sortie du serveur, et le dit`() {
        val before = planned()
        runBlocking { outings.change("s1", LATER, null) }
        phone.answerPage()
        phone.refuse(409, "outing_limit_reached")
        assertEquals(SyncOutcome.DONE, phone.sync())

        assertEquals(before, planned())
        assertEquals("p1", phone.refusal()?.label)
        assertEquals(EntryKind.CHANGE_OUTING to "outing_limit_reached", refusalCode())
    }

    @Test
    fun `une annulation refusée rend la sortie dans sa dernière version`() {
        runBlocking { outings.cancel("s1") }
        assertTrue(planned().isEmpty())
        val moved = outingJson("s1", "u2", answers = mapOf("u2" to "present"))
            .replace("2027-01-05T19", "2027-02-06T12")
        phone.answerPage("outings" to listOf(moved))
        phone.refuse(403, "not_outing_author")
        assertEquals(SyncOutcome.DONE, phone.sync())

        val outing = planned().single()
        assertEquals("u2" to mapOf("u2" to OutingAnswer.PRESENT), outing.authorId to outing.answers)
        assertEquals(LocalDateTime.of(2027, 2, 6, 12, 0).month, outing.plannedAt.month)
        assertEquals(EntryKind.DELETE_OUTING to "not_outing_author", refusalCode())
    }

    @Test
    fun `annuler une sortie déjà annulée réussit, mais pas une sortie reprise par un repas`() {
        runBlocking { outings.cancel("s1") }
        phone.answerPage()
        phone.refuse(404, "outing_not_found")
        assertEquals(SyncOutcome.DONE, phone.sync())
        assertTrue(planned().isEmpty())
        assertNull(phone.refusal())

        phone.answerPage("outings" to listOf(outingJson("s2", USER_ID)))
        phone.sync()
        listOf("outing_closed", "meal_already_linked").forEach { code ->
            runBlocking { outings.cancel("s2") }
            phone.answerPage()
            phone.refuse(409, code)
            assertEquals(SyncOutcome.DONE, phone.sync())
            assertEquals(EntryKind.DELETE_OUTING to code, refusalCode())
            assertEquals(listOf("s2"), planned().map { it.id })
            runBlocking { phone.refusal()?.let { rule.database.syncState().removeRefusal(it.id) } }
        }
    }

    @Test
    fun `je viens à la sortie que je propose, sauf si je réponds autre chose`() {
        val id = runBlocking { outings.propose(LATER, "p1") }
        assertEquals(OutingAnswer.PRESENT, answerOf(id))

        runBlocking { outings.answer(id, OutingAnswer.MAYBE) }
        assertEquals(OutingAnswer.MAYBE, answerOf(id))
    }

    @Test
    fun `une sortie proposée puis annulée hors ligne ne prévient personne`() {
        val id = runBlocking { outings.propose(LATER, "p1") }
        assertEquals(USER_ID, planned().single { it.id == id }.authorId)
        runBlocking {
            outings.answer(id, OutingAnswer.PRESENT)
            outings.cancel(id)
        }
        assertEquals(listOf("s1"), planned().map { it.id })

        phone.answerPage()
        phone.refuse(404, "outing_not_found")
        assertEquals(SyncOutcome.DONE, phone.sync())
        assertEquals(listOf("GET /sync", "DELETE /outings/$id"), sentLines())
        assertNull(phone.refusal())
    }

    private fun cancelWhileSending(answer: MockResponse.Builder): String = runBlocking {
        val id = outings.propose(LATER, "p1")
        phone.answerPage()
        rule.server.enqueue(answer.headersDelay(500, TimeUnit.MILLISECONDS).build())
        rule.answer(204)
        val passage = async(Dispatchers.IO) { phone.sync() }
        repeat(2) { rule.server.takeRequest() }
        outings.cancel(id)
        assertEquals(SyncOutcome.DONE, passage.await())
        id
    }

    @Test
    fun `annulée pendant l'envoi de son ajout, la sortie est aussi annulée chez les autres`() {
        val answer = """{"data":${outingJson("en-vol", USER_ID)}}"""
        cancelWhileSending(MockResponse.Builder().code(201).body(answer))

        assertEquals("DELETE", phone.requests().single().method)
        assertEquals(emptyList<String>(), planned().map { it.id } - setOf("s1", "en-vol"))
    }

    @Test
    fun `annulée pendant l'envoi d'un ajout refusé, la sortie ne dérange plus`() {
        cancelWhileSending(MockResponse.Builder().code(409).body("""{"code":"crew_not_ready","message":""}"""))

        assertNull(phone.refusal())
        assertEquals(listOf("s1"), planned().map { it.id })
    }

    @Test
    fun `une proposition refusée emporte ses réponses et ne le dit qu'une fois`() {
        runBlocking { outings.answer(outings.propose(LATER, "p1"), OutingAnswer.PRESENT) }
        phone.answerPage()
        phone.refuse(409, "outing_limit_reached")
        assertEquals(SyncOutcome.DONE, phone.sync())

        assertEquals(listOf("s1"), planned().map { it.id })
        assertEquals(listOf("GET /sync", "POST /outings"), sentLines())
        assertEquals("p1", phone.refusal()?.label)
    }

    private fun recordMeal() = runBlocking { phone.drafts.record(phone.draft.copy(outingId = "s1")) }

    @Test
    fun `le repas clôt la sortie, sous l'identifiant du repas que le serveur a gardé`() {
        recordMeal()
        assertTrue(planned().isEmpty())
        phone.answerPage()
        phone.answerMeal(mealJson("m2"))
        rule.answer(200, """{"data":${outingJson("s1", USER_ID, mealId = "m2")}}""")
        assertEquals(SyncOutcome.DONE, phone.sync())

        val requests = phone.requests()
        assertEquals(listOf("GET /sync", "POST /meals", "PUT /outings/s1/meal"), requests.map { it.line() })
        assertTrue("Le contrat n'a pas ce champ", "outingId" !in requests[1].text())
        assertEquals("""{"mealId":"m2"}""", requests[2].text())
        assertTrue(planned().isEmpty())
    }

    @Test
    fun `un repas refusé ou supprimé rend sa sortie`() {
        recordMeal()
        phone.answerPage()
        phone.refuse(422, "invalid_participants")
        assertEquals(SyncOutcome.DONE, phone.sync())
        assertEquals(listOf("GET /sync", "POST /meals"), sentLines())
        assertEquals(listOf("s1"), planned().map { it.id })

        recordMeal()
        runBlocking { phone.edits.delete("m1") }
        assertEquals(listOf("s1"), planned().map { it.id })
    }
}

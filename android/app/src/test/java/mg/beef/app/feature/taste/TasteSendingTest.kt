package mg.beef.app.feature.taste

import android.app.Application
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.SyncPayload
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.session.data.AccountStore
import mg.beef.app.feature.taste.data.RoomTasteRepository
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val BEN_LOVES_PIZZA = """{"userId":"u2","answers":[{"family":"pizza","answer":"love"}]}"""
private const val ANA_AVOIDS_PORK = """{"userId":"$USER_ID","answers":[{"family":"pork","answer":"never"}]}"""
private val BenAnswers = "u2" to mapOf(TasteFamily.PIZZA to TasteAnswer.LOVE)
private val LoveCheese = mapOf(TasteFamily.CHEESE to TasteAnswer.LOVE)

/** Mes réponses se voient tout de suite, partent par la file et résistent à la liste complète du serveur. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class TasteSendingTest {
    @get:Rule
    val phone = ServerRule()
    private val tastes by lazy { RoomTasteRepository(phone.database, phone.scheduler, { NOW }, { ZoneOffset.UTC }) }
    private val synchronizer by lazy { phone.synchronizer { 0 } }
    private val account by lazy { AccountStore(phone.database, phone.photos) }

    @Before
    fun signIn() {
        runBlocking {
            phone.database.syncState().save(SyncStateEntity(USER_ID))
            phone.tokens.save("jeton")
        }
        receive(BEN_LOVES_PIZZA)
    }

    private fun answerPage(vararg people: String) =
        phone.answer(200, PageJson("k", lists = mapOf("tastes" to people.toList())).toString())

    private fun receive(vararg people: String) {
        answerPage(*people)
        assertEquals(SyncOutcome.DONE, sync())
        phone.receivedRequests()
    }

    private fun sync() = runBlocking { synchronizer.run() }

    private fun save(answers: Map<TasteFamily, TasteAnswer>) = runBlocking { tastes.saveMyAnswers(answers) }

    private fun memory() = runBlocking { tastes.memory.first() }

    private fun answers() = memory().answers

    @Test
    fun `la liste reçue remplace celle du téléphone`() {
        assertEquals(mapOf(BenAnswers), answers())

        receive(ANA_AVOIDS_PORK)

        assertEquals(mapOf(USER_ID to mapOf(TasteFamily.PORK to TasteAnswer.NEVER)), answers())
    }

    @Test
    fun `une famille ou une réponse inconnue est ignorée`() {
        receive(
            BEN_LOVES_PIZZA,
            """{"userId":"u3","answers":[{"family":"futur","answer":"love"},{"family":"rice","answer":"futur"}]}"""
        )

        assertEquals(mapOf(BenAnswers), answers())
    }

    @Test
    fun `un serveur plus ancien n'envoie pas les goûts`() {
        val page = PageJson("k").toString().replace("\"tastes\":[], ", "")
        assertTrue("tastes" !in page)

        assertEquals(emptyList<Any>(), BeefJson.decodeFromString<SyncPayload>(page).tastes)
    }

    @Test
    fun `mes réponses survivent à une réception, puis restent une fois envoyées`() {
        save(LoveCheese)
        assertEquals(1, phone.scheduler.requestCount)
        assertEquals(mapOf(BenAnswers, USER_ID to LoveCheese), answers())

        answerPage(BEN_LOVES_PIZZA, ANA_AVOIDS_PORK)
        phone.answer(503)
        assertEquals(SyncOutcome.RETRY_LATER, sync())
        assertEquals(mapOf(BenAnswers, USER_ID to LoveCheese), answers())

        phone.receivedRequests()
        answerPage(BEN_LOVES_PIZZA, ANA_AVOIDS_PORK)
        phone.answer(204)
        assertEquals(SyncOutcome.DONE, sync())
        assertEquals(listOf("GET /sync", "PUT /profile/tastes"), phone.receivedRequests())
        assertEquals(mapOf(BenAnswers, USER_ID to LoveCheese), answers())
    }

    @Test
    fun `seul le dernier choix part, dans le format du contrat`() {
        save(LoveCheese)
        save(mapOf(TasteFamily.PORK to TasteAnswer.NEVER))
        answerPage()
        phone.answer(204)
        assertEquals(SyncOutcome.DONE, sync())

        val requests = generateSequence { phone.server.takeRequest(0, TimeUnit.SECONDS) }.toList()
        assertEquals(2, requests.size)
        assertEquals("""{"answers":[{"family":"pork","answer":"never"}]}""", requests.last().body?.utf8())
    }

    @Test
    fun `tout retirer s'envoie aussi, et me fait disparaître des goûts connus`() {
        receive(ANA_AVOIDS_PORK)
        save(emptyMap())
        assertTrue(answers().isEmpty())

        answerPage(ANA_AVOIDS_PORK)
        phone.answer(204)
        assertEquals(SyncOutcome.DONE, sync())

        val requests = generateSequence { phone.server.takeRequest(0, TimeUnit.SECONDS) }.toList()
        assertEquals("""{"answers":[]}""", requests.last().body?.utf8())
        assertTrue(answers().isEmpty())
    }

    @Test
    fun `des réponses refusées reprennent celles du serveur et le disent`() {
        save(LoveCheese)
        answerPage(ANA_AVOIDS_PORK)
        phone.answer(422, """{"message":"","errors":{}}""")
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(mapOf(USER_ID to mapOf(TasteFamily.PORK to TasteAnswer.NEVER)), answers())
        val refusal = runBlocking { phone.database.syncState().observeFirstRefusal().first() }
        assertEquals(EntryKind.SET_TASTES, refusal?.kind)
    }

    @Test
    fun `quitter le groupe efface les goûts mais garde les lieux passés ce soir`() {
        runBlocking {
            tastes.skipTonight("p1")
            account.leaveCrew()
        }

        assertTrue(answers().isEmpty())
        assertEquals("p1", memory().skips.single().placeId)
    }

    @Test
    fun `la déconnexion efface tout`() {
        runBlocking {
            tastes.skipTonight("p1")
            assertTrue(account.close())
        }

        assertTrue(answers().isEmpty() && memory().skips.isEmpty())
    }

    @Test
    fun `un autre compte ne retrouve rien du précédent`() {
        runBlocking {
            tastes.skipTonight("p1")
            assertEquals(null, account.open("u9", crew = null, losesUnfinished = false))
        }

        assertTrue(answers().isEmpty() && memory().skips.isEmpty())
    }
}

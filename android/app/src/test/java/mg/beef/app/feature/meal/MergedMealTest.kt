package mg.beef.app.feature.meal

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.line
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.personJson
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Ana et Ben ont ouvert le même repas sans réseau : le serveur garde celui de Ben, `m2`. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class MergedMealTest {
    @get:Rule
    val rule = ServerRule()
    private val phone by lazy { MealPhone(rule) }
    private val people = listOf(personJson(USER_ID, "Ana", null, emptyList()), personJson("u2", "Ben"))
    private val kept = mealJson("m2", people = people, isRated = false)

    @Test
    fun `tout ce qui désignait le repas ouvert ici suit celui du serveur`() {
        phone.start()
        rule.photos.fileOf("f1").apply { parentFile?.mkdirs() }.writeText("jpeg")
        runBlocking {
            phone.drafts.record(phone.draft.copy(photoIds = listOf("f1")))
            phone.meals.markRevealSeen("m1")
        }
        phone.fill("d1")
        phone.rate("d1" to 4)
        phone.answerPage()
        phone.answerMeal(kept)
        repeat(2) { rule.answer(503) }
        assertEquals(SyncOutcome.RETRY_LATER, phone.sync())

        val memories = runBlocking { rule.database.meals().observeMemories().first() }
        assertEquals(listOf("m2"), memories.map { it.meal.id })
        assertTrue(phone.waiting("m1").isEmpty())
        val kinds = listOf(EntryKind.ADD_PHOTO, EntryKind.FILL_SHARE, EntryKind.RATE_MEAL)
        assertEquals(kinds.toSet(), phone.waiting("m2").map { it.kind }.toSet())
        val open = phone.meal("m1")
        assertEquals("m2" to listOf("d1"), open.id to open.myDishes.map { it.id })
        assertTrue(open.isRevealSeen)
        assertEquals(4, open.myRating?.tastes?.get("d1"))
    }

    @Test
    fun `la page restée ouverte continue d'agir sur le bon repas`() {
        phone.start()
        runBlocking { phone.drafts.record(phone.draft) }
        phone.answerPage()
        phone.answerMeal(kept)
        phone.sync()
        phone.requests()

        phone.fill("d1", mealId = "m1")
        phone.rate("d1" to 3, mealId = "m1")
        phone.answerPage()
        repeat(2) { phone.answerMeal(mealJson("m2")) }
        assertEquals(SyncOutcome.DONE, phone.sync())

        val lines = listOf("GET /sync", "PUT /meals/m2/dishes", "PUT /meals/m2/rating")
        assertEquals(lines, phone.requests().map { it.line() })
        assertFalse(phone.meal("m1").people.any { !it.hasRated })
    }

    @Test
    fun `une page de synchronisation qui apporte d'abord l'autre repas ne le double pas`() {
        phone.start()
        runBlocking { phone.drafts.record(phone.draft) }
        phone.answerPage("meals" to listOf(kept))
        phone.answerMeal(kept)
        assertEquals(SyncOutcome.DONE, phone.sync())

        assertEquals(1, runBlocking { rule.database.meals().observeMemories().first() }.size)
        assertEquals("m2", phone.meal("m1").id)
    }
}

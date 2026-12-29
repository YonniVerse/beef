package mg.beef.app.feature.meal

import android.app.Application
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.EveryoneAte
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.line
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.personJson
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.meal.domain.DishChoice
import mg.beef.app.feature.meal.domain.MealFacts
import mg.beef.app.feature.meal.domain.MealStage
import mg.beef.app.feature.meal.ui.facts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Ce que chacun change dans un repas ouvert : visible tout de suite, envoyé dans l'ordre que le serveur attend. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class MealShareTest {
    @get:Rule
    val rule = ServerRule()
    private val phone by lazy { MealPhone(rule) }
    private val nobodyAte =
        listOf(personJson(USER_ID, "Ana", null, emptyList()), personJson("u2", "Ben", null, emptyList()))

    private fun startWith(people: List<String>, isRated: Boolean = false) =
        phone.start(mealJson("m1", people = people, isRated = isRated))

    @Test
    fun `une part remplacée avant l'envoi ne part qu'une fois, et la note la suit`() {
        phone.start()
        runBlocking { phone.drafts.record(phone.draft) }
        phone.fill("d1")
        phone.rate("d1" to 4)
        phone.fill("d2")
        phone.fill("d1")
        phone.rate("d1" to 5)
        assertEquals(listOf("d1"), phone.meal().myDishes.map { it.id })

        phone.answerPage()
        phone.answerMeal(mealJson("m1", people = nobodyAte, isRated = false), 201)
        repeat(2) { phone.answerMeal(mealJson("m1")) }
        assertEquals(SyncOutcome.DONE, phone.sync())

        val sent = phone.requests()
        val lines = listOf("GET /sync", "POST /meals", "PUT /meals/m1/dishes", "PUT /meals/m1/rating")
        assertEquals(lines, sent.map { it.line() })
        assertEquals("""{"dishes":[{"menuItemId":"d1","price":32000}]}""", sent[2].text())
        assertTrue(""""score":5""" in sent[3].text())
    }

    @Test
    fun `un plat partagé se voit chez les deux avant l'envoi, et part avec les personnes`() {
        startWith(nobodyAte)
        phone.fill("d1", sharedWith = listOf("u2"))

        assertEquals(listOf("u2"), phone.meal().myDishes.single().sharedWith)
        val ben = phone.meal().people.single { it.id == "u2" }
        assertEquals(USER_ID to listOf(USER_ID), ben.filledById to ben.dishes.single().sharedWith)

        phone.answerPage()
        val shared = listOf(
            personJson(USER_ID, "Ana", sharedWith = listOf("u2")),
            personJson("u2", "Ben", USER_ID, sharedWith = listOf(USER_ID))
        )
        phone.answerMeal(mealJson("m1", people = shared, isRated = false))
        phone.sync()
        assertTrue(""""sharedWith":["u2"]""" in phone.requests().last().text())
        assertEquals(listOf("u2"), phone.meal().myDishes.single().sharedWith)
    }

    @Test
    fun `un partage inchangé ne se redit pas, l'arrêter se dit`() {
        val shared = listOf(
            personJson(USER_ID, "Ana", sharedWith = listOf("u2")),
            personJson("u2", "Ben", sharedWith = listOf(USER_ID))
        )
        startWith(shared)
        phone.fill("d1", "d2", sharedWith = listOf("u2"))
        assertTrue("""{"menuItemId":"d1","price":32000}""" in phone.waiting().single().body)
        assertEquals(listOf("u2"), phone.meal().myDishes.first { it.id == "d1" }.sharedWith)

        phone.fill("d1")
        assertTrue(""""sharedWith":[]""" in phone.waiting().single().body)
        assertTrue(phone.meal().people.all { person -> person.dishes.all { it.sharedWith.isEmpty() } })
    }

    @Test
    fun `le repas enregistré montre déjà le plat partagé chez les deux`() {
        phone.start()
        val choice = DishChoice("d1", sharedWith = listOf("u2"))
        runBlocking { phone.drafts.record(phone.draft.withShare(USER_ID, listOf(choice))) }

        assertEquals(listOf(listOf("u2"), listOf(USER_ID)), phone.meal().people.map { it.dishes.single().sharedWith })
    }

    @Test
    fun `ma part en attente survit à la réception du repas`() {
        startWith(nobodyAte)
        phone.fill("d2")
        phone.answerPage("meals" to listOf(mealJson("m1", people = nobodyAte, isRated = false)))
        rule.answer(503)
        phone.sync()

        assertEquals(listOf("d2"), phone.meal().myDishes.map { it.id })
        assertEquals(MealStage.TO_RATE, phone.meal().stage)
    }

    @Test
    fun `dépanner nomme la personne et ne touche pas à ma part`() {
        startWith(nobodyAte)
        phone.fill("d1", personId = "u2")
        val ben = phone.meal().people.single { it.id == "u2" }
        assertEquals(USER_ID to listOf("d1"), ben.filledById to ben.dishes.map { it.id })
        assertTrue(phone.meal().myDishes.isEmpty())

        phone.answerPage()
        phone.answerMeal(mealJson("m1", people = nobodyAte, isRated = false))
        phone.sync()
        assertTrue(""""userId":"u2"""" in phone.requests().last().text())
    }

    @Test
    fun `un plat changé après la note la retient jusqu'à son goût`() {
        startWith(nobodyAte)
        phone.fill("d1")
        phone.rate("d1" to 4)
        phone.fill("d1", "d2")
        assertEquals(listOf("d2"), phone.meal().dishesToRate.map { it.id })

        phone.answerPage()
        phone.answerMeal(mealJson("m1", people = listOf(personJson(USER_ID, "Ana", dishIds = listOf("d1", "d2")))))
        assertEquals(SyncOutcome.DONE, phone.sync())
        assertEquals(listOf("GET /sync", "PUT /meals/m1/dishes"), phone.requests().map { it.line() })
        assertEquals(MealStage.TO_RATE, phone.meal().stage)

        phone.rate("d1" to 4, "d2" to 2)
        phone.answerPage()
        phone.answerMeal(mealJson("m1"))
        phone.sync()
        assertTrue(phone.requests().last().text().contains(""""menuItemId":"d2","score":2"""))
        assertTrue(phone.waiting().isEmpty())
    }

    @Test
    fun `une part refusée revient à celle du serveur et dit pourquoi`() {
        startWith(EveryoneAte, isRated = true)
        phone.fill()
        phone.answerPage()
        phone.refuse(409, "share_rated")
        assertEquals(SyncOutcome.DONE, phone.sync())

        assertEquals(listOf("d1"), phone.meal().myDishes.map { it.id })
        assertEquals("share_rated", phone.refusal()?.code)
    }

    @Test
    fun `changer d'avis sur sa présence n'envoie que le dernier choix`() {
        startWith(listOf(personJson("u2", "Ben"), personJson("u3", "Chloé")))
        runBlocking {
            phone.edits.setPresence("m1", isPresent = true)
            assertEquals("Ana", phone.meal().self?.name)
            phone.edits.setPresence("m1", isPresent = false)
        }
        assertNull(phone.meal().self)
        phone.answerPage()
        phone.answerMeal(mealJson("m1", people = EveryoneAte))
        phone.sync()
        assertEquals(listOf("GET /sync", "DELETE /meals/m1/participation"), phone.requests().map { it.line() })
    }

    @Test
    fun `corriger n'envoie que les champs changés, en une fois, et efface avec un nul`() {
        startWith(EveryoneAte)
        fun correct(edit: (MealFacts) -> MealFacts) = runBlocking {
            val before = phone.meal().facts
            phone.edits.correct("m1", before, edit(before))
        }
        correct { it }
        assertTrue(phone.waiting().isEmpty())
        correct { it.copy(extras = it.extras.copy(waitMinutes = null)) }
        correct { it.copy(extras = it.extras.copy(packagingFee = 2000)) }
        assertEquals(null to 2000L, phone.meal().extras.run { waitMinutes to packagingFee })

        phone.answerPage()
        phone.answerMeal(mealJson("m1"))
        phone.sync()
        val sent = phone.requests().drop(1).single()
        assertEquals("PATCH /meals/m1", sent.line())
        assertEquals("""{"waitMinutes":null,"packagingFee":2000}""", sent.text())
    }

    @Test
    fun `supprimer un repas jamais envoyé n'envoie ni son ouverture ni ses plats`() {
        phone.start()
        runBlocking {
            phone.drafts.record(phone.draft)
            phone.edits.delete("m1")
        }
        assertNull(phone.find("m1"))
        phone.answerPage()
        phone.refuse(404, "meal_not_found")
        assertEquals(SyncOutcome.DONE, phone.sync())

        assertEquals(listOf("GET /sync", "DELETE /meals/m1"), phone.requests().map { it.line() })
        assertNull(phone.refusal())
        assertEquals(0, runBlocking { rule.database.meals().count("m1") })
    }

    @Test
    fun `une suppression que les photos retardent se retente, un refus rend le repas`() {
        startWith(EveryoneAte)
        runBlocking { phone.edits.delete("m1") }
        phone.answerPage()
        phone.refuse(503, "photos_unavailable")
        assertEquals(SyncOutcome.RETRY_LATER, phone.sync())
        assertNull(phone.find("m1"))

        phone.answerPage()
        phone.refuse(409, "meal_shared")
        assertEquals(SyncOutcome.DONE, phone.sync())
        assertEquals("p1", phone.meal().placeName)
        assertEquals(EntryKind.DELETE_MEAL, phone.refusal()?.kind)
    }

    @Test
    fun `un repas supprimé par un autre emporte ce qui attendait, et le dit une fois`() {
        startWith(nobodyAte)
        phone.fill("d1")
        phone.rate("d1" to 4)
        phone.answer(PageJson("k", deletedMealIds = listOf("m1")))
        assertEquals(SyncOutcome.DONE, phone.sync())

        assertNull(phone.find("m1"))
        assertTrue(phone.waiting().isEmpty())
        assertEquals("p1" to "meal_not_found", phone.refusal()?.run { label to code })
        assertFalse(phone.requests().any { it.method == "PUT" })
    }
}

package mg.beef.app.feature.budget

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.budget.ui.BudgetExits
import mg.beef.app.feature.budget.ui.BudgetPage
import mg.beef.app.feature.budget.ui.BudgetViewModel
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.taste.ANA
import mg.beef.app.feature.taste.BEN
import mg.beef.app.feature.taste.CLEO
import mg.beef.app.feature.taste.MemoryTastes
import mg.beef.app.feature.taste.NOW
import mg.beef.app.feature.taste.answers
import mg.beef.app.feature.taste.dish
import mg.beef.app.feature.taste.domain.TasteAnswer.LOVE
import mg.beef.app.feature.taste.domain.TasteAnswer.NEVER
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory
import mg.beef.app.feature.taste.pizza
import mg.beef.app.feature.taste.place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val AMOUNT = "Somme en ariary"
private const val FIND = "Trouver où manger"
private const val SKIP = "Pas ce soir"

/** Les espaces des montants sont insécables et étroites. */
private fun money(text: String) = text.replace(Regex("(?<=\\d) (?=\\d)"), "\u202F")

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h852dp-mdpi")
class BudgetPageTest {
    @get:Rule
    val screen = ScreenRule()
    private val members = listOf(CrewMember(ANA, "Ana"), CrewMember(BEN, "Ben"), CrewMember(CLEO, "Cleo"))
    private val crew = Crew("c1", "Groupe", checkNotNull(InviteCode.parse("BEEF2345")), true, members, ANA)
    private val events = mutableListOf<String>()

    private val pizzeria = place(
        "su",
        pizza("3 Formaggi", 29_000, "Mozzarella, brie"),
        pizza("Genova", 27_000, "Pesto, mozzarella")
    ).copy(name = "Su e Giù")
    private val grill = place("grill", dish("Kebab", 12_000, ingredients = "")).copy(name = "K-Bar Grill")
    private var places by mutableStateOf(listOf(pizzeria, grill))
    private val loves = answers(Triple(ANA, TasteFamily.CHEESE, LOVE), Triple(BEN, TasteFamily.CHEESE, LOVE))

    private fun show(memory: TasteMemory = loves, worker: CoroutineDispatcher = Dispatchers.Unconfined): MemoryTastes {
        val tastes = MemoryTastes(start = memory)
        val viewModel = BudgetViewModel(tastes, worker) { NOW }
        val exits = BudgetExits({ events += "fermé" }, { events += "lieu $it" }, { events += "jeu" })
        screen.show { BudgetPage(places, crew, here = null, viewModel, exits) }
        return tastes
    }

    /** Tout le monde vient. */
    private fun find() {
        screen.tap("Ben")
        screen.tap("Cleo")
        screen.tap(FIND)
    }

    private fun assertShown(vararg texts: String) = texts.forEach {
        assertTrue("$it, dans ${screen.texts()}", screen.isShown(money(it)))
    }

    @Test
    fun `une somme et des amis donnent un lieu, pourquoi, quoi commander et ce qui reste`() {
        show()
        find()

        assertShown("Su e Giù", "Ben et toi, vous aimez le fromage.", "2 pizzas pour trois", "56 000 Ar")
        assertShown("29 000 Ar, à découvrir", "Il vous reste 4 000 Ar")
        assertTrue(screen.isDescribed("Ana, Ben") || screen.isDescribed("Ana, Cleo") || screen.isDescribed("Ben, Cleo"))

        screen.tap("On y va")
        assertEquals(listOf("lieu su"), events)
    }

    @Test
    fun `la somme se tape au clavier, et ce qui n'est pas un chiffre est ignoré`() {
        show()
        screen.type(AMOUNT, "0024 000 Ar")
        screen.tap(FIND)
        assertShown("K-Bar Grill", "12 000 Ar", "Il te reste 12 000 Ar")
    }

    @Test
    fun `un montant rapide remplace la somme, une somme vide ne cherche rien`() {
        show()
        screen.type(AMOUNT, "")
        screen.tap(FIND)
        assertShown("Vous avez combien ?", "Bêta")

        screen.tap(money("20 000"))
        screen.tap(FIND)
        assertShown("K-Bar Grill")
    }

    @Test
    fun `par personne et chacun son plat changent la réponse`() {
        show()
        screen.type(AMOUNT, "29000")
        screen.tap("Par personne")
        screen.tap("Chacun son plat")
        find()
        assertShown("Su e Giù")
        assertFalse(screen.texts().any { "pizzas pour" in it })
    }

    @Test
    fun `pas ce soir fait venir la suivante, et annuler rend la première`() {
        val tastes = show()
        find()
        screen.tap(SKIP)
        assertShown("Su e Giù reviendra demain.", "K-Bar Grill", "36 000 Ar", "Il vous reste 24 000 Ar")
        assertEquals(listOf("su"), tastes.memory.value.skips.map { it.placeId })

        screen.tap("Annuler")
        assertShown("Su e Giù", "2 pizzas pour trois")
        assertFalse("Su e Giù reviendra demain." in screen.texts())
        assertTrue(tastes.memory.value.skips.isEmpty())
    }

    @Test
    fun `plus aucun lieu se dit, avec de quoi changer la somme sans la perdre`() {
        show()
        screen.type(AMOUNT, "61000")
        find()
        screen.tap(SKIP)
        screen.tap(SKIP)
        assertShown("Rien d'autre à proposer pour 61 000 Ar", "K-Bar Grill reviendra demain.")

        screen.tap("Changer la somme")
        assertShown("Vous avez combien ?")
        screen.tap(FIND)
        assertShown("Rien à proposer pour 61 000 Ar")
    }

    @Test
    fun `retour et la croix reviennent à la demande, gardée telle quelle`() {
        show()
        find()
        screen.pressBack()
        assertShown("Vous avez combien ?")
        screen.tap(FIND)
        assertShown("2 pizzas pour trois")
        screen.tap("Revenir à la somme")
        assertShown("Vous avez combien ?")
        assertTrue(events.isEmpty())
        screen.tap("Fermer")
        assertEquals(listOf("fermé"), events)
    }

    @Test
    fun `une nouvelle fenêtre garde la proposition`() {
        show()
        find()
        screen.reopenAfterKill()
        assertShown("2 pizzas pour trois")
    }

    @Test
    fun `les prix sûrs passent d'abord, puis ce qui manque se dit`() {
        val unsure = place("doute", pizza("Reine", 29_000), pizza("Mystère", price = null)).copy(name = "Chez Bao")
        places = listOf(place("vide").copy(name = "Chez Tovo"), unsure, grill)
        show()
        find()
        assertShown("K-Bar Grill")
        screen.tap(SKIP)
        screen.tap(SKIP)
        val said = screen.texts()
        assertTrue("$said", "Chez Bao" in said || "Chez Tovo" in said)
    }

    @Test
    fun `un prix manquant donne un total au moins`() {
        places = listOf(place("doute", pizza("Reine", 29_000), pizza("Mystère", price = null)))
        show()
        find()
        assertShown("Au moins 29 000 Ar, un prix manque", "prix inconnu, à découvrir")
        assertFalse(screen.texts().any { "vous reste" in it })
    }

    @Test
    fun `plusieurs prix manquants se comptent`() {
        val ham = dish("Jambon", 20_000, ingredients = "Jambon")
        places = listOf(place("doute", ham, dish("Riz", null)))
        val pork = TasteFamily.PORK
        show(answers(Triple(ANA, pork, LOVE), Triple(BEN, pork, NEVER), Triple(CLEO, pork, NEVER)))
        find()
        assertShown("Au moins 20 000 Ar, 2 prix manquent")

        places = listOf(place("sans prix", dish("Riz", null)))
        screen.settle()
        assertShown("Aucun prix connu, à vérifier sur place")
    }

    @Test
    fun `un lieu sans carte le dit`() {
        places = listOf(place("vide"))
        show()
        find()
        assertShown("On n'a pas encore sa carte. Regarde les prix avant de commander.")
    }

    @Test
    fun `un doute se dit en mots`() {
        places = listOf(grill)
        show(answers(Triple(BEN, TasteFamily.PORK, NEVER), Triple(BEN, TasteFamily.MUSHROOM, NEVER)))
        find()
        assertShown("On ne sait pas s'il y a du porc ou des champignons.")
        assertEquals(1, screen.texts().count { it.startsWith("On ne sait pas") })
    }

    @Test
    fun `mal connu, je suis invité au jeu, mais pas pour les autres`() {
        show(TasteMemory())
        find()
        screen.scrollTo("Dire ce que tu aimes")
        screen.tap("Dire ce que tu aimes")
        assertEquals(listOf("jeu"), events)

        show(answers(Triple(ANA, TasteFamily.CHEESE, LOVE)))
        find()
        assertFalse("On connaît mal tes goûts." in screen.texts())
    }

    @Test
    fun `revenir en arrière arrête le calcul en cours`() {
        val worker = StandardTestDispatcher()
        show(worker = worker)
        find()
        assertShown("On regarde les cartes")
        screen.pressBack()
        assertShown(FIND)
        worker.scheduler.advanceUntilIdle()
        screen.settle()
        assertShown(FIND)

        screen.tap(FIND)
        worker.scheduler.advanceUntilIdle()
        screen.settle()
        assertShown("2 pizzas pour trois")
    }

    @Test
    fun `une carte lue après la demande change la proposition`() {
        places = emptyList<Place>()
        show()
        find()
        assertShown("Rien à proposer pour 60 000 Ar")
        places = listOf(pizzeria)
        screen.settle()
        assertShown("2 pizzas pour trois")
    }

    @Test
    @Config(qualifiers = "w360dp-h740dp-mdpi")
    fun `en très grand texte, rien ne déborde`() {
        RuntimeEnvironment.setFontScale(2f)
        show()
        listOf("20 000", "40 000", "Par personne", FIND).forEach { assertInside(money(it)) }
        screen.scrollTo("Ben")
        screen.tap("Ben")
        screen.tap(FIND)
        listOf("Su e Giù", SKIP, "On y va").forEach { assertInside(it) }
    }

    private fun assertInside(text: String) {
        val bounds = screen.boundsOf(text)
        assertTrue("$text : $bounds", bounds.left >= 0f && bounds.right <= 360f && bounds.height > 0f)
    }
}

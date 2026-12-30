package mg.beef.app.feature.choose

import android.app.Application
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.choose.domain.DrawRequest
import mg.beef.app.feature.choose.domain.DrawSource
import mg.beef.app.feature.choose.ui.ChooseViewModel
import mg.beef.app.feature.choose.ui.DrawExits
import mg.beef.app.feature.choose.ui.DrawPage
import mg.beef.app.feature.choose.ui.TasteDrawViewModel
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.taste.ANA
import mg.beef.app.feature.taste.BEN
import mg.beef.app.feature.taste.MemoryTastes
import mg.beef.app.feature.taste.NOW
import mg.beef.app.feature.taste.answers
import mg.beef.app.feature.taste.dish
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory
import mg.beef.app.feature.taste.place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val SWITCH = "Selon vos goûts"
private const val WHO = "Qui vient ?"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h1400dp-mdpi")
class DrawByTasteTest {
    @get:Rule
    val screen = ScreenRule()
    private val members = listOf(CrewMember(ANA, "Ana"), CrewMember(BEN, "Toky"))
    private val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, ANA)
    private val porkOnly = place("Le Cochon", dish("Rôti", ingredients = "Porc"))
    private val places = listOf(porkOnly, place("Le Riz", dish("Riz", ingredients = "Riz")), place("Sans carte"))
        .map { it.copy(fanIds = listOf(ANA)) }
    private val noPork = Triple(BEN, TasteFamily.PORK, TasteAnswer.NEVER)
    private val lovesRice = Triple(ANA, TasteFamily.RICE, TasteAnswer.LOVE)
    private val choose = ChooseViewModel({ null }, Random(0))
    private var gameCount = 0

    private fun show(memory: TasteMemory = TasteMemory(), shown: List<Place> = places) {
        val tastes = TasteDrawViewModel(MemoryTastes(ANA, memory), { NOW }, Dispatchers.Unconfined)
        val exits = DrawExits({ }, { }, { }, { }, onPlay = { gameCount++ })
        screen.show {
            val uiState by choose.uiState.collectAsState()
            DrawPage(shown, crew, choose, uiState, exits) { tastes }
        }
    }

    @Test
    fun `décoché, le hasard ne tient compte de personne`() {
        show(answers(noPork))

        assertFalse(WHO in screen.texts())
        assertTrue(screen.isShown("Tirer parmi 3 lieux"))
    }

    @Test
    fun `coché, un lieu où quelqu'un ne peut rien manger sort du tirage, et un lieu sans carte y reste`() {
        show(answers(noPork, lovesRice))
        screen.tap(SWITCH)
        assertTrue("Je viens déjà, Toky pas encore", screen.isShown("Tirer parmi 3 lieux"))

        screen.tap("Toky")

        assertTrue(screen.isShown("Tirer parmi 2 lieux"))
        assertFalse("Le Cochon" in screen.texts())
        assertTrue("Sans carte" in screen.texts())

        screen.tap("Tirer parmi 2 lieux")
        assertTrue(choose.uiState.value.draw?.slips.orEmpty().none { it.id == porkOnly.id })
        val first = choose.uiState.value.draw?.winner?.id
        screen.settle()
        screen.tap("Relancer")
        assertTrue(first != null && first != choose.uiState.value.draw?.winner?.id)
    }

    @Test
    fun `un lieu aimé sort plus souvent`() {
        show(answers(lovesRice))
        screen.tap(SWITCH)
        val winners = (1..300).map {
            screen.tapDraw()
            checkNotNull(choose.uiState.value.draw).winner.id.also { choose.closeDraw() }
        }
        assertTrue("$winners", winners.count { it == "Le Riz" } > 300 / 2)
        assertEquals(3, winners.toSet().size)
    }

    private fun ScreenRule.tapDraw() {
        frame(16)
        press("Tirer parmi 3 lieux").lift()
        frame(16)
    }

    @Test
    fun `une personne mal connue se dit, et je peux dire mes goûts tout de suite`() {
        show()
        screen.tap(SWITCH)
        assertTrue(screen.isShown("On connaît mal tes goûts. Le jeu prend une minute."))
        screen.tap("Toky")
        assertTrue(screen.isShown("On connaît mal tes goûts et ceux de Toky. Le jeu prend une minute."))
        screen.tap("Commencer le jeu")
        assertEquals(1, gameCount)

        show(answers(lovesRice))
        assertTrue(screen.isShown("On connaît mal les goûts de Toky. Le jeu prend une minute."))
        assertFalse("Commencer le jeu" in screen.texts())
    }

    @Test
    fun `si aucun lieu ne va à tous, la page le dit, et un seul restant s'ouvre directement`() {
        choose.ask(DrawRequest(isByTaste = true, companionIds = setOf(BEN)))
        show(answers(noPork), places.take(1))
        assertTrue(screen.isShown("Aucun de ces lieux ne vous va ce soir."))

        val ticked = places.take(2).map { it.id }.toSet()
        show(answers(noPork))
        choose.ask(DrawRequest(DrawSource.SELECTION, selectedIds = ticked, isByTaste = true, companionIds = setOf(BEN)))
        screen.settle()
        assertTrue(screen.isShown("Un seul lieu possible : Le Riz. Pas besoin de tirer au sort."))
        assertTrue(screen.isShown("Voir ce lieu"))
    }
}

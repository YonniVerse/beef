package mg.beef.app.feature.taste

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.ui.TasteGamePage
import mg.beef.app.feature.taste.ui.TastesPage
import mg.beef.app.feature.taste.ui.TastesUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val LOVE = "J'adore"
private const val NEVER = "Je n'en mange pas"
private const val SKIP = "Passer"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp-mdpi")
class TasteScreensTest {
    @get:Rule
    val screen = ScreenRule()
    private var uiState by mutableStateOf<TastesUiState?>(TastesUiState())
    private var closeCount = 0
    private var gameCount = 0
    private val given get() = uiState?.answers.orEmpty()

    private fun answer(family: TasteFamily, answer: TasteAnswer?) {
        uiState = TastesUiState(if (answer == null) given - family else given + (family to answer))
    }

    private fun showGame() = screen.show { TasteGamePage(uiState, ::answer, onClose = { closeCount++ }) }

    private fun showTastes() = screen.show {
        TastesPage(uiState, ::answer, onPlay = { gameCount++ }, onClose = { closeCount++ })
    }

    @Test
    fun `répondre garde la réponse et montre l'aliment suivant`() {
        showGame()
        assertTrue(screen.isShown("Le fromage"))
        assertTrue(screen.isDescribed("Étape 1 sur 15"))

        screen.tap(LOVE)

        assertEquals(mapOf(TasteFamily.CHEESE to TasteAnswer.LOVE), given)
        assertTrue(screen.isShown("Le porc"))
        assertFalse(screen.isShown("Le fromage"))
    }

    @Test
    fun `passer ne répond pas, et on peut revenir changer sa réponse`() {
        showGame()
        assertFalse("Question d'avant" in screen.spokenTexts())
        screen.tap(SKIP)
        assertTrue(given.isEmpty())
        screen.tap(NEVER)
        assertTrue(screen.isShown("Le zébu"))

        screen.tap("Question d'avant")
        assertTrue(screen.isShown("Le porc"))
        assertEquals(listOf(NEVER), screen.selectedTexts())

        screen.pressBack()
        assertTrue(screen.isShown("Le fromage"))
        assertEquals(emptyList<String>(), screen.selectedTexts())
        assertEquals(0, closeCount)
    }

    @Test
    fun `la croix arrête à tout moment`() {
        showGame()
        screen.tap(LOVE)
        screen.tap("Fermer")
        assertEquals(1, closeCount)
    }

    @Test
    fun `le jeu reprend au premier aliment sans réponse, et se ferme après le dernier`() {
        uiState = TastesUiState((TasteFamily.entries - TasteFamily.NOODLES).associateWith { TasteAnswer.MEH })
        showGame()
        assertTrue(screen.isShown("Les pâtes"))

        screen.tap(LOVE)

        assertEquals(1, closeCount)
        assertEquals(TasteAnswer.LOVE, given[TasteFamily.NOODLES])
    }

    @Test
    fun `la question survit à l'arrêt de l'app, et attend mes réponses pour commencer`() {
        uiState = null
        showGame()
        assertFalse(LOVE in screen.texts())
        uiState = TastesUiState()
        screen.settle()
        screen.tap(SKIP)
        screen.tap(SKIP)

        screen.reopenAfterKill()

        assertTrue(screen.isShown("Le zébu"))
    }

    @Test
    fun `en très grand texte, le mot et les trois réponses se voient`() {
        RuntimeEnvironment.setFontScale(2f)
        uiState = TastesUiState(TasteFamily.entries.take(7).associateWith { TasteAnswer.MEH })
        showGame()
        listOf("Les champignons", LOVE, "Bof", NEVER).forEach { assertTrue(it, screen.isShown(it)) }
        val word = screen.boundsOf("Les champignons")
        assertTrue("$word", word.left >= 0 && word.right <= 393)
        assertEquals(screen.heightOf("Les champignons").toFloat(), word.height, 1f)
    }

    @Test
    @Config(qualifiers = "w786dp-h393dp-land-mdpi")
    fun `couché, les réponses se rangent côte à côte`() {
        showGame()
        assertEquals(screen.boundsOf(LOVE).center.y, screen.boundsOf(NEVER).center.y, 1f)
        assertTrue(screen.boundsOf("Le fromage").bottom <= screen.boundsOf(LOVE).top)
    }

    @Test
    fun `mes goûts se rangent par réponse, et le groupe les voit`() {
        uiState = TastesUiState(
            mapOf(TasteFamily.PORK to TasteAnswer.NEVER, TasteFamily.SEAFOOD to TasteAnswer.LOVE)
        )
        showTastes()

        val lines = listOf("Tu adores", "Fruits de mer", "Tu n'en manges pas", "Porc")
        assertEquals(lines, screen.texts().filter { it in lines })
        assertFalse("Rien n'est noté bof", "Bof" in screen.texts())
        assertTrue(screen.isShown("Bêta"))
        assertTrue(screen.isShown("Ton groupe les voit, pour choisir un lieu qui va à tout le monde."))
        screen.tap("Reprendre le jeu")
        assertEquals(1, gameCount)
    }

    @Test
    fun `une réponse se change ou se retire`() {
        uiState = TastesUiState(mapOf(TasteFamily.PORK to TasteAnswer.NEVER))
        showTastes()

        screen.tap("Porc")
        assertEquals(listOf(NEVER), screen.selectedTexts())
        screen.tap(LOVE)
        assertEquals(TasteAnswer.LOVE, given[TasteFamily.PORK])
        assertFalse("Le panneau se ferme", NEVER in screen.texts())

        screen.tap("Porc")
        screen.tap("Retirer")
        assertTrue(given.isEmpty())
    }

    @Test
    fun `sans réponse, la page invite au jeu`() {
        showTastes()
        assertFalse("Tu adores" in screen.texts())
        screen.tap("Commencer le jeu")
        assertEquals(1, gameCount)
    }

    @Test
    fun `chaque réponse s'annonce comme un choix`() {
        uiState = TastesUiState(mapOf(TasteFamily.CHEESE to TasteAnswer.LOVE))
        showGame()
        screen.pressBack()
        assertEquals(listOf(LOVE), screen.selectedTexts())
        assertTrue(SemanticsProperties.LiveRegion in screen.semanticsOf("Le fromage"))
    }
}

package mg.beef.app.feature.map

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import mg.beef.app.core.ui.PanelStop
import mg.beef.app.core.ui.PullPanelState
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.choose.domain.PlaceFilter
import mg.beef.app.feature.map.ui.PeekActions
import mg.beef.app.feature.map.ui.PeekedPlace
import mg.beef.app.feature.map.ui.PlacePeek
import mg.beef.app.feature.map.ui.PlacesPanel
import mg.beef.app.feature.map.ui.PlacesPanelActions
import mg.beef.app.feature.map.ui.PlacesPanelContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val ADD = "Ajouter un lieu"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp-mdpi")
class PlacesPanelTest {
    @get:Rule
    val screen = ScreenRule()
    private val state = PullPanelState()
    private var content by mutableStateOf(PlacesPanelContent(PanelSamples.places, PanelSamples.crew))
    private var peeked by mutableStateOf<PeekedPlace?>(null)
    private val events = mutableListOf<String>()

    private val actions = PlacesPanelActions(
        onOpenPlace = { events += "lieu $it" },
        onFilter = { content = content.copy(filter = it) },
        onAddPlace = { events += "ajout $it" },
        onAround = { events += "autour" },
        onDraw = { events += "hasard" },
        onBudget = { events += "budget" }
    )
    private val peekActions = PeekActions(
        onOpen = { place, _ -> events += "lieu ${place.id}" },
        onFavorite = { events += "favori ${it.id}" },
        onNext = { events += "suivant" },
        onClose = {
            events += "fermé"
            peeked = null
        }
    )

    private fun show() = screen.show {
        Box(Modifier.fillMaxSize()) {
            PlacesPanel(state, content, actions)
            PlacePeek(peeked, peekActions, Modifier.align(Alignment.BottomCenter).fillMaxWidth())
        }
    }

    private fun peek(place: PeekedPlace) {
        peeked = place
        screen.settle()
    }

    @Test
    fun `le résumé dit la carte la plus proche d'être finie`() {
        show()

        assertTrue(screen.isShown("À reprendre"))
        assertTrue(screen.isShown("Chez Tovo, encore 3 plats"))
    }

    @Test
    fun `une bande neuve voit par où commencer`() {
        content = content.copy(places = PanelSamples.untouched)
        show()

        assertTrue(screen.isShown("Par où commencer ?"))
        assertTrue(screen.isShown("Aucune carte entamée"))
        screen.tap("Liste")
        assertTrue(screen.isShown("Leur carte est déjà relevée"))
        assertTrue(screen.isShown("24 plats à goûter"))
    }

    @Test
    fun `les boutons ouvrent, agrandissent et replient sans glisser`() {
        show()
        screen.tap("Liste")
        assertEquals(PanelStop.HALF, state.stop)
        screen.tap("Tout voir")
        assertEquals(PanelStop.FULL, state.stop)
        screen.tap("Plan")
        assertEquals(PanelStop.SUMMARY, state.stop)
    }

    @Test
    fun `tout voir mène à la liste entière`() {
        show()
        screen.tap("Liste")
        screen.tap("Tout voir")

        assertTrue(screen.isShown("Favoris"))
        assertTrue(screen.isShown("Tous les lieux"))
        assertFalse(screen.isShown("Les envies du groupe"))
    }

    @Test
    fun `ajouter un lieu reste en bas à moitié, ouvert et après défilement`() {
        show()
        assertFalse(screen.isShown(ADD))
        screen.tap("Liste")
        val half = screen.boundsOf(ADD)
        screen.tap("Tout voir")
        assertEquals(half, screen.boundsOf(ADD))
        // Une liste paresseuse ne connaît sa longueur qu'en avançant.
        repeat(15) { screen.scrollToEnd() }
        assertEquals(half, screen.boundsOf(ADD))
        assertTrue(screen.boundsOf(PanelSamples.places.last().name).bottom <= half.top)

        screen.tap(ADD)
        assertEquals(listOf("ajout "), events)
    }

    @Test
    fun `une recherche sans résultat propose d'ajouter ce nom`() {
        content = content.copy(typed = "Chez Bema")
        show()
        screen.tap("Liste")
        assertTrue(screen.isShown("Aucun lieu"))
        assertFalse("Un seul bouton d'ajout", ADD in screen.texts())
        screen.tap("Ajouter « Chez Bema »")

        assertEquals(listOf("ajout Chez Bema"), events)
    }

    @Test
    fun `sans résultat à cause des seuls filtres, le bouton fixe reste`() {
        content = content.copy(places = PanelSamples.untouched, filter = PlaceFilter(isFavorite = true))
        show()
        screen.tap("Liste")

        assertTrue(screen.isShown("Aucun lieu"))
        assertTrue(screen.isShown(ADD))
    }

    @Test
    fun `sans position, la liste ne prétend pas être triée par distance`() {
        show()
        screen.tap("Liste")
        screen.tap("Tout voir")
        assertTrue(screen.isShown("Tous les lieux"))
        assertFalse(screen.texts().any { it.endsWith(" km") || it.endsWith(" m") })

        content = content.copy(here = PanelSamples.places.first().position)
        screen.settle()
        assertTrue(screen.isShown("Tous les lieux, du plus proche au plus loin"))
    }

    @Test
    fun `une ligne ouvre son lieu`() {
        show()
        screen.tap("Liste")
        screen.tap("Chez Tovo")

        assertEquals(listOf("lieu tovo"), events)
    }

    @Test
    @Config(qualifiers = "w360dp-h740dp-mdpi")
    fun `les trois façons de choisir tiennent dans l'écran, même en très grand texte`() {
        content = content.copy(places = PanelSamples.places.take(1))
        listOf(1f, 2f).forEach { scale ->
            RuntimeEnvironment.setFontScale(scale)
            show()
            if (state.stop == PanelStop.SUMMARY) screen.tap("Liste")
            if (state.stop == PanelStop.HALF) screen.tap("Tout voir")
            screen.scrollTo("Avec un budget")
            listOf("Autour de moi", "Au hasard", "Avec un budget").forEach { text ->
                val bounds = screen.boundsOf(text)
                assertTrue("$text à $scale : $bounds", bounds.left >= 20f && bounds.right <= 340f)
            }
            screen.tap("Avec un budget")
        }
        assertEquals(listOf("budget", "budget"), events)
    }

    @Test
    fun `un filtre garde les lieux qui lui répondent`() {
        content = content.copy(filter = PlaceFilter(isUnfinished = true))
        show()
        screen.tap("Liste")

        assertTrue(screen.isShown("Chez Tovo"))
        assertTrue(screen.isShown("3 lieux"))
        assertFalse("Le Quai" in screen.texts())
        assertFalse("À reprendre" in screen.texts())
    }

    @Test
    fun `retour ferme la fiche, puis replie le panneau`() {
        show()
        screen.tap("Liste")
        peek(PeekedPlace(PanelSamples.places.first()))
        screen.pressBack()
        assertEquals(listOf("fermé"), events)
        assertEquals(PanelStop.HALF, state.stop)

        screen.pressBack()
        assertEquals(PanelStop.SUMMARY, state.stop)
    }

    @Test
    fun `la fiche dit le lieu, la distance et où en est sa carte`() {
        show()
        peek(PeekedPlace(PanelSamples.places.first(), meters = 250.0, sameSpotCount = 3))

        assertTrue(screen.isShown("250 m, Restaurant, 12 rue Colbert"))
        assertTrue(screen.isShown("21 goûtés sur 24"))
        screen.tap("Voir le suivant, 3 lieux ici")
        screen.tap("Mettre en favori")
        screen.tap("Fermer la fiche")
        assertEquals(listOf("suivant", "favori tovo", "fermé"), events)
        assertFalse(screen.isDescribed("Fermer la fiche"))
    }

    @Test
    fun `tirer la fiche vers le bas la ferme, un petit écart la garde`() {
        show()
        peek(PeekedPlace(PanelSamples.places.first()))
        val resting = screen.boundsOf("21 goûtés sur 24").top
        screen.press("21 goûtés sur 24").slide(18f + 20f, steps = 4).rest(200).lift()
        screen.settle()
        assertEquals(resting, screen.boundsOf("21 goûtés sur 24").top, 0.5f)

        val finger = screen.press("21 goûtés sur 24").slide(18f + 20f)
        val before = screen.boundsOf("21 goûtés sur 24").top
        finger.slide(30f)
        assertEquals(before + 30f, screen.boundsOf("21 goûtés sur 24").top, 0.5f)
        finger.rest(200).lift()
        screen.settle()
        assertEquals(listOf("fermé"), events)
    }

    @Test
    fun `tirer la fiche vers le haut ouvre le lieu`() {
        show()
        peek(PeekedPlace(PanelSamples.places.first()))
        screen.press("21 goûtés sur 24").slide(-18f - 60f, steps = 4).lift()
        screen.settle()

        assertEquals(listOf("lieu tovo"), events)
    }

    @Test
    @Config(qualifiers = "w786dp-h393dp-land-mdpi")
    fun `couché, la colonne montre la liste et l'ajout sans rien tirer`() {
        show()

        assertTrue(screen.isShown("Chez Tovo"))
        assertTrue(screen.isShown(ADD))
        assertFalse("Tout voir" in screen.texts())
    }

    @Test
    @Config(qualifiers = "w360dp-h740dp-mdpi")
    fun `en très grand texte, le titre et les boutons tiennent dans l'écran`() {
        RuntimeEnvironment.setFontScale(2f)
        show()
        screen.tap("Liste")

        listOf("À reprendre", "Tout voir", "Plan", ADD).forEach { text ->
            val bounds = screen.boundsOf(text)
            assertTrue("$text : $bounds", bounds.right <= 360f && bounds.height > 0f)
        }
        assertTrue(screen.boundsOf("Chez Tovo").top < screen.boundsOf(ADD).top)
    }

    @Test
    @Config(qualifiers = "w786dp-h393dp-land-mdpi")
    fun `couché et en très grand texte, l'ajout passe sous le titre`() {
        RuntimeEnvironment.setFontScale(2f)
        show()

        assertTrue(screen.boundsOf(ADD).top >= screen.boundsOf("À reprendre").bottom)
    }
}

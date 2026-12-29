package mg.beef.app.feature.map

import android.app.Application
import mg.beef.app.core.ui.PanelStop
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.choose.ui.Here
import mg.beef.app.feature.map.ui.CrewStatus
import mg.beef.app.feature.place.domain.CityArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val SEARCH = "Un lieu, un plat ou un type"
private const val ADD = "Ajouter un lieu"
private const val LOCATE = "Revenir à moi"
private const val CLOSE_PEEK = "Fermer la fiche"

/** Accueil debout : la recherche, le panneau, la fiche d'un lieu et la barre ensemble. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w360dp-h740dp-mdpi")
class MapHomeTest {
    @get:Rule
    val screen = ScreenRule()
    private val home = HomeStage(screen)
    private val stop get() = home.sheets.panel.stop
    private val quai = PanelSamples.places[1]
    private val sorona = PanelSamples.places[2]

    @Test
    fun `chercher ouvre le panneau en entier, et le replier vide la recherche`() {
        home.show()
        screen.tap(SEARCH)
        assertEquals(PanelStop.FULL, stop)

        screen.type(SEARCH, "Sorona")
        assertTrue(screen.isShown("1 lieu"))
        assertTrue("La recherche reste au-dessus", screen.boundsOf(SEARCH).bottom < screen.boundsOf("1 lieu").top)
        screen.pressBack()

        assertEquals(PanelStop.SUMMARY, stop)
        assertTrue(screen.isShown("À reprendre"))
        assertFalse("Sorona" in screen.texts().first())
    }

    @Test
    fun `toucher un lieu replie le panneau et montre sa fiche, que retour ferme avant tout`() {
        home.show()
        screen.tap("Liste")
        assertEquals(PanelStop.HALF, stop)

        home.touch(sorona)

        assertEquals(PanelStop.SUMMARY, stop)
        assertTrue(screen.isShown("Sorona"))
        assertFalse("Le panneau couvert ne se lit plus", "À reprendre" in screen.spokenTexts())
        screen.pressBack()
        assertNull(home.places.selected)
        assertTrue("À reprendre" in screen.spokenTexts())
    }

    @Test
    fun `chercher ferme la fiche ouverte`() {
        home.show()
        home.touch(sorona)
        screen.tap(SEARCH)

        assertNull(home.places.selected)
        assertEquals(PanelStop.FULL, stop)
    }

    @Test
    fun `des lieux au même endroit se voient l'un après l'autre`() {
        home.show()
        home.touch(quai, sorona)
        val next = screen.texts().first { it.startsWith("Voir le suivant") }

        screen.tap(next)
        assertEquals(sorona, home.places.selected)
        screen.tap(next)
        assertEquals(quai, home.places.selected)

        home.places = home.places.copy(selectedId = PanelSamples.places.last().id)
        home.settle()
        assertFalse("Un lieu tout juste ajouté", screen.texts().any { it.startsWith("Voir le suivant") })
    }

    @Test
    fun `les boutons du plan restent juste au-dessus du panneau ou de la fiche`() {
        home.show()
        val summary = screen.boundsOf("À reprendre").top
        assertTrue(screen.boundsOf(LOCATE).bottom in summary - 60..summary)

        home.touch(sorona)

        val peek = screen.boundsOf(CLOSE_PEEK).top
        assertTrue(screen.boundsOf(LOCATE).bottom in peek - 60..peek)
        assertTrue("La fiche couvre le résumé", peek <= summary)
        assertTrue(screen.isShown("© OpenStreetMap, Protomaps"))
    }

    @Test
    fun `panneau ouvert en entier, les boutons du plan ne prennent plus d'appui`() {
        home.show()
        screen.tap("Liste")
        screen.tap("Tout voir")

        assertTrue(screen.boundsOf(LOCATE).left >= 360)
        assertTrue(screen.boundsOf("Agrandir le plan").left >= 360)
    }

    @Test
    fun `ouvrir le panneau ne change pas les marges du plan`() {
        home.show()
        val cover = home.sheets.cover
        assertTrue(cover.toString(), cover.top > 0 && cover.bottom > 0)

        screen.tap("Liste")
        assertEquals(cover, home.sheets.cover)
        screen.tap("Tout voir")
        assertEquals(cover, home.sheets.cover)

        home.touch(sorona)
        assertTrue("${home.sheets.cover} après $cover", home.sheets.cover.bottom >= cover.bottom)
    }

    @Test
    fun `un refus de la position est expliqué et ne bloque rien`() {
        home.show()
        screen.tap("Liste")
        assertEquals("Ouvrir la liste ne demande rien", 0, home.permissionCount)
        screen.tap("Plan")

        screen.tap(LOCATE)

        assertTrue(screen.texts().toString(), screen.texts().any { "pas accès à ta position" in it })
        assertEquals(1, home.permissionCount)
        screen.tap("J'ai compris")
        screen.tap("Liste")
        assertEquals(PanelStop.HALF, stop)
    }

    @Test
    fun `une position cherchée sans appui échoue en silence`() {
        home.show()
        home.choose = home.choose.copy(here = Here.NotFound)
        screen.settle()

        assertFalse(screen.texts().any { "introuvable" in it })
    }

    @Test
    fun `la position trouvée range la liste et donne les distances`() {
        home.choose = home.choose.copy(here = Here.At(CityArea.center, isPicked = false))
        home.show()
        home.touch(sorona)

        assertTrue(screen.texts().toString(), screen.texts().any { it.contains(" m, ") })
    }

    @Test
    fun `ajouter un lieu se lit en toutes lettres, sans rond plus seul`() {
        home.show()
        assertFalse(screen.isDescribed(ADD))
        screen.tap("Liste")
        screen.tap(ADD)

        assertEquals("ajout ", home.events.last())
    }

    @Test
    fun `sans réseau, un mot le dit sur le plan et rien ne bouge`() {
        home.show()
        val before = screen.boundsOf("À reprendre")
        assertFalse("Hors ligne" in screen.texts())

        home.status = CrewStatus(isOffline = true)
        screen.settle()

        assertTrue(screen.isShown("Hors ligne"))
        assertEquals(before, screen.boundsOf("À reprendre"))
    }

    @Test
    fun `sans aucun lieu, l'attente est dite et la recherche ne casse rien`() {
        home.places = home.places.copy(places = emptyList())
        home.show()

        assertTrue(screen.texts().any { it.startsWith("Les lieux arrivent") })
        screen.tap(SEARCH)
        assertEquals(PanelStop.SUMMARY, stop)
        home.places = home.places.copy(places = PanelSamples.places)
        home.settle()
        assertEquals("La liste s'ouvre dès qu'elle existe", PanelStop.FULL, stop)
    }

    @Test
    fun `l'attente et une commande laissent au plan plus d'un tiers de l'écran`() {
        home.isWaiting = true
        home.orders = listOf(HomeStage.order)
        home.show()

        val cover = home.sheets.cover
        assertTrue(cover.toString(), 740 - cover.top - cover.bottom > 740 / 3)
        assertTrue(screen.boundsOf("Agrandir le plan").top >= screen.boundsOf(SEARCH).bottom)
    }

    @Test
    fun `en très grand texte, tout reste à sa place avec l'attente et une commande`() {
        RuntimeEnvironment.setFontScale(2f)
        home.isWaiting = true
        home.orders = listOf(HomeStage.order)
        home.show()

        assertTrue(screen.boundsOf(SEARCH).bottom < screen.boundsOf("À reprendre").top)
        assertTrue(screen.isShown("Liste"))
        assertTrue(screen.isShown("Ajouter un repas"))
    }

    @Test
    fun `le nom du groupe est visible sur le plan sans doubler le hors ligne`() {
        home.status = CrewStatus(unreadCount = 3, isOffline = true)
        home.show()

        assertTrue(screen.isShown("Bande"))
        assertTrue(screen.isShown("3"))
        assertEquals(1, screen.texts().count { it == "Hors ligne" })
    }
}

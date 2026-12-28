package mg.beef.app.feature.navigation

import android.app.Application
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.map.HomeStage
import mg.beef.app.feature.map.PanelSamples
import mg.beef.app.feature.map.ui.CrewChips
import mg.beef.app.feature.map.ui.CrewStatus
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.outing.ui.OutingsHeader
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val MAP_MENTION = "© OpenStreetMap, Protomaps"
private const val SEARCH = "Un lieu, un plat ou un type"

/** Téléphone couché, avec une commande en cours : le cas où la hauteur manque le plus. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w786dp-h393dp-land-mdpi")
class LandscapeTest {
    @get:Rule
    val screen = ScreenRule()
    private val members = listOf(CrewMember("ana", "Ana"))
    private val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, "ana")
    private val order = Order("o1", "ana", "Ana", "p1", "Le Lieu", MealMode.DELIVERY, startedAt = 0, isStopped = true)
    private val home = HomeStage(screen).apply { orders = listOf(order) }

    @Test
    fun `la recherche et les lieux tiennent dans la colonne, la mention reste sur le plan`() {
        home.show()

        val search = screen.boundsOf(SEARCH)
        val column = home.sheets.cover.left
        assertTrue(search.right <= column && screen.boundsOf("Chez Tovo").right <= column)
        assertTrue(search.bottom < screen.boundsOf("Chez Tovo").top)
        assertTrue(screen.boundsOf(MAP_MENTION).left >= column)
        assertTrue(screen.boundsOf("Revenir à moi").left >= column)
    }

    @Test
    fun `le plan garde plus de la moitié de l'écran à côté de la colonne`() {
        home.show()

        val cover = home.sheets.cover
        assertTrue(cover.toString(), 393 - cover.top - cover.bottom > 393 / 2)
        assertTrue(cover.toString(), 786 - cover.left > 786 / 2)
    }

    @Test
    fun `la fiche se pose dans la colonne, et retour vide la recherche`() {
        home.show()
        home.touch(PanelSamples.places[2])
        assertTrue(screen.boundsOf("Fermer la fiche").right <= home.sheets.cover.left)

        screen.tap(SEARCH)
        screen.type(SEARCH, "Mora")
        assertTrue(screen.isShown("1 lieu"))
        screen.pressBack()
        assertTrue(screen.isShown("À reprendre"))
    }

    @Test
    fun `la commande en cours tient à côté de la barre`() {
        home.show()

        val order = screen.texts().first { it.startsWith("Le Lieu") }
        assertTrue(screen.boundsOf(order).right < screen.boundsOf("Plan").left)
        assertTrue(screen.boundsOf(order).bottom > screen.boundsOf("Plan").top)
    }

    @Test
    fun `en très grand texte, l'attente et une commande laissent la liste défiler`() {
        RuntimeEnvironment.setFontScale(2f)
        home.isWaiting = true
        home.show()
        assertTrue(screen.isShown("À reprendre"))

        screen.scrollToEnd()

        val room = screen.boundsOf("Plan").top - screen.boundsOf(SEARCH).bottom
        assertTrue("$room", room >= 72)
        assertFalse("Le titre défile avec la liste", screen.isShown("À reprendre"))
    }

    @Test
    fun `l'en-tête des sorties tient sur une ligne`() {
        screen.show { OutingsHeader({ CrewChips(crew, CrewStatus(), { }, { }) }, tab = 0, onSelect = { }) }

        assertEquals(screen.boundsOf("Bande").center.y, screen.boundsOf("Calendrier").center.y, 1f)
    }

    @Test
    fun `sans réseau, la bande le dit sous son nom, et rien d'autre ne bouge`() {
        screen.show { CrewChips(crew, CrewStatus(), { }, { }) }
        val bell = screen.boundsOf("Notifications, 0 non lues")
        assertFalse("Hors ligne" in screen.texts())

        screen.show { CrewChips(crew, CrewStatus(isOffline = true), { }, { }) }

        assertTrue(screen.boundsOf("Hors ligne").top >= screen.boundsOf("Bande").center.y)
        assertEquals(bell, screen.boundsOf("Notifications, 0 non lues"))
    }
}

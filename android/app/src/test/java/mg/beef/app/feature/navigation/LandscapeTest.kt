package mg.beef.app.feature.navigation

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.Modifier
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.map.ui.CrewChips
import mg.beef.app.feature.map.ui.CrewStatus
import mg.beef.app.feature.map.ui.MapControls
import mg.beef.app.feature.map.ui.MapCover
import mg.beef.app.feature.map.ui.PlaceCards
import mg.beef.app.feature.map.ui.TopActions
import mg.beef.app.feature.map.ui.TopControls
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.outing.ui.OutingsHeader
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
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
import org.robolectric.annotation.Config

private const val MAP_MENTION = "© OpenStreetMap, Protomaps"
private const val SEARCH = "Chercher où manger"

/** Téléphone couché, avec une commande en cours : le cas où la hauteur manque le plus. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w786dp-h393dp-land-mdpi")
class LandscapeTest {
    @get:Rule
    val screen = ScreenRule()
    private val members = listOf(CrewMember("ana", "Ana"))
    private val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, "ana")
    private val order = Order("o1", "ana", "Ana", "p1", "Le Lieu", MealMode.DELIVERY, startedAt = 0, isStopped = true)
    private var cover = MapCover()

    private fun showMap() = screen.show {
        val places = listOf(Place("p2", "La Table", PlaceType.BAR, CityArea.center))
        Box(Modifier.fillMaxSize()) {
            MapControls(
                onCover = { change -> cover = change(cover) },
                top = { TopControls(crew, CrewStatus(), TopActions({ }, { }, { }, { }), it) },
                cards = { PlaceCards(rememberPagerState { 1 }, places, crew, true, { _, _ -> }, { }) },
                dock = { HomeDock(listOf(order), { }) { BeefDock(MapKey, { }, { }, it) } }
            )
        }
    }

    @Test
    fun `la mention du plan et la fiche laissent voir la recherche`() {
        showMap()

        val search = screen.boundsOf(SEARCH)
        assertTrue(search.bottom < screen.boundsOf(MAP_MENTION).top)
        assertTrue(search.bottom < screen.boundsOf("La Table").top)
        assertEquals("Sur une ligne", screen.boundsOf("Bande").center.y, search.center.y, 1f)
    }

    @Test
    fun `le plan garde plus de la moitié de la hauteur à côté de la fiche`() {
        showMap()

        assertTrue(cover.toString(), 393 - cover.top - cover.bottom > 393 / 2)
        assertTrue(cover.toString(), cover.left in 1..786 * 3 / 5)
    }

    @Test
    fun `la commande en cours tient à côté de la barre`() {
        showMap()

        assertTrue(screen.boundsOf("Le Lieu").right < screen.boundsOf("Plan").left)
        assertTrue(screen.boundsOf("Le Lieu").bottom > screen.boundsOf("Plan").top)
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

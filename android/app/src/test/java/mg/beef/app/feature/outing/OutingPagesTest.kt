package mg.beef.app.feature.outing

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalDateTime
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.outing.domain.OutingAnswer
import mg.beef.app.feature.outing.domain.OutingMoment
import mg.beef.app.feature.outing.domain.PlanStart
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.outing.ui.OutingActions
import mg.beef.app.feature.outing.ui.OutingScreen
import mg.beef.app.feature.outing.ui.PlanOutingContent
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp")
class OutingPagesTest {
    @get:Rule
    val screen = ScreenRule()
    private val place = Place("p1", "Essai Sans Carte", PlaceType.RESTAURANT, CityArea.center)
    private val members = listOf(CrewMember("ana", "Ana"), CrewMember("ben", "Ben"))
    private val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, "ana")
    private val outing = PlannedOuting("s1", "ben", LocalDateTime.of(2026, 12, 30, 19, 30), "p1")

    @Test
    fun `les lieux trouvés se voient au-dessus du clavier`() {
        var height by mutableStateOf(700.dp)
        val start = PlanStart(OutingMoment(LocalDate.now()))
        screen.show {
            Column(Modifier.height(height)) { PlanOutingContent(start, listOf(place), emptyList()) { _, _ -> } }
        }
        screen.tap("Autre lieu")
        // La place qui reste sur un Pixel 3a XL quand le clavier est ouvert.
        height = 440.dp
        screen.settle()

        screen.type("Rechercher un lieu", "sans")

        assertTrue(screen.isShown("Essai Sans Carte"))
        assertTrue(screen.boundsOf("Essai Sans Carte").bottom < screen.boundsOf("Proposer à la bande").top)
    }

    private fun showOuting(shown: PlannedOuting, crew: Crew = this.crew) {
        val actions = OutingActions(onClose = { }, onAnswer = { }, onChange = { }, onCancel = { }, onRecordMeal = { })
        screen.show { OutingScreen(shown, place, crew, LocalDate.of(2026, 12, 28), actions) }
    }

    @Test
    fun `la page dit qui propose, et ne lui reproche pas son silence`() {
        showOuting(outing)

        assertTrue(screen.texts().toString(), "Proposée par Ben" in screen.texts())
        assertEquals("Seule Ana doit répondre", 1, screen.texts().count { it == "N'a pas encore répondu" })
    }

    @Test
    fun `la réponse de qui propose se lit, et ma sortie dit que c'est moi`() {
        showOuting(outing.copy(authorId = "ana", answers = mapOf("ana" to OutingAnswer.MAYBE)))

        assertTrue(screen.texts().toString(), "Proposée par toi" in screen.texts())
        assertEquals("Le choix et ma ligne", 2, screen.texts().count { it == "Peut-être" })
    }

    @Test
    fun `répondre vient avant modifier, qui reste un lien`() {
        showOuting(outing)

        assertTrue(screen.boundsOf("Je viens").bottom < screen.boundsOf("Modifier la sortie").top)
        assertTrue("Un lien, pas un bouton large", screen.boundsOf("Modifier la sortie").left < 40 * 2)
        screen.settle()
        assertTrue(screen.texts().indexOf("Je viens") < screen.texts().indexOf("Modifier la sortie"))
    }

    @Test
    fun `une sortie proposée par quelqu'un parti ne nomme personne`() {
        showOuting(outing.copy(authorId = "parti"))

        assertTrue(screen.texts().none { it.startsWith("Proposée") })
    }
}

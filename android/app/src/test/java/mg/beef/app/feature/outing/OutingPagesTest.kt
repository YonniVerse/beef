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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.outing.domain.CalendarMeal
import mg.beef.app.feature.outing.domain.OutingAnswer
import mg.beef.app.feature.outing.domain.OutingMoment
import mg.beef.app.feature.outing.domain.OutingRepository
import mg.beef.app.feature.outing.domain.PlanStart
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.outing.ui.OutingActions
import mg.beef.app.feature.outing.ui.OutingPage
import mg.beef.app.feature.outing.ui.OutingScreen
import mg.beef.app.feature.outing.ui.OutingsViewModel
import mg.beef.app.feature.outing.ui.PlanOutingContent
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp")
class OutingPagesTest {
    @get:Rule
    val screen = ScreenRule()
    private val place = Place("p1", "Essai Sans Carte", PlaceType.RESTAURANT, CityArea.center)
    private val members = listOf(CrewMember("ana", "Ana"), CrewMember("ben", "Ben"))
    private val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, "ana")
    private val outing = PlannedOuting("s1", "ben", LocalDateTime.of(2026, 12, 30, 19, 30), "p1")

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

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
        assertTrue(screen.boundsOf("Essai Sans Carte").bottom < screen.boundsOf("Proposer au groupe").top)
    }

    private fun showOuting(shown: PlannedOuting, crew: Crew = this.crew) {
        val actions = OutingActions(onClose = { }, onAnswer = { }, onChange = { }, onCancel = { }, onRecordMeal = { })
        screen.show { OutingScreen(shown, place, crew, LocalDate.of(2026, 12, 28), actions) }
    }

    @Test
    fun `la page dit qui propose, et ne lui reproche pas son silence`() {
        showOuting(outing)

        assertTrue(screen.texts().toString(), "Proposée par Ben" in screen.texts())
        assertEquals("Seule Ana doit répondre", "On attend ta réponse.", screen.texts().single { "attend" in it })
    }

    @Test
    fun `la réponse de qui propose se lit, et ma sortie dit que c'est moi`() {
        showOuting(outing.copy(authorId = "ana", answers = mapOf("ana" to OutingAnswer.MAYBE)))

        assertTrue(screen.texts().toString(), "Proposée par toi" in screen.texts())
        assertTrue(screen.texts().toString(), screen.texts().any { "Tu hésites." in it })
        assertTrue(screen.isDescribed("Ana (toi) : Hésite"))
    }

    @Test
    fun `ma chaise s'approche de la table quand je viens et recule quand j'hésite`() {
        fun chairOf(answer: OutingAnswer, state: String): Float {
            showOuting(outing.copy(answers = mapOf("ana" to answer, "ben" to OutingAnswer.PRESENT)))
            return screen.boundsOf("Ana (toi) : $state").center.y
        }

        val seated = chairOf(OutingAnswer.PRESENT, "Vient")
        assertTrue("Ben et toi venez" in screen.texts())
        assertTrue("Tout le monde a répondu." in screen.texts())
        assertTrue(seated < chairOf(OutingAnswer.MAYBE, "Hésite"))
        assertTrue("Ben vient" in screen.texts())
    }

    @Test
    fun `une sortie proposée par quelqu'un parti ne nomme personne`() {
        showOuting(outing.copy(authorId = "parti"))

        assertTrue(screen.texts().none { it.startsWith("Proposée") })
    }

    @Test
    fun `l auteur qui propose voit annuler sans défiler`() {
        val others = (3..8).map { CrewMember("c$it", "Membre $it") }
        val authorCrew = crew.copy(members = members + others)
        val withPhoto = place.copy(photo = "https://exemple.test/p.jpg", largePhoto = "https://exemple.test/g.jpg")
        val actions = OutingActions(onClose = { }, onAnswer = { }, onChange = { }, onCancel = { }, onRecordMeal = { })
        screen.show {
            OutingScreen(outing.copy(authorId = "ana"), withPhoto, authorCrew, LocalDate.of(2026, 12, 28), actions)
        }

        assertTrue(screen.texts().toString(), screen.isShown("Annuler la sortie"))
        assertTrue(screen.boundsOf("Je viens").bottom < screen.boundsOf("Annuler la sortie").top)
    }

    @Test
    fun `un autre membre ne voit pas annuler`() {
        showOuting(outing)

        assertTrue(screen.texts().none { it == "Annuler la sortie" })
    }

    @Test
    fun `annuler une sortie future demande confirmation avant de partir`() {
        val repository = RecordingOutings(listOf(outing.copy(authorId = "ana")))
        val viewModel = OutingsViewModel(repository)
        screen.show {
            OutingPage("s1", listOf(place), crew, onClose = { }, onRecordMeal = { }, viewModel = viewModel)
        }

        screen.tap("Annuler la sortie")
        assertTrue(screen.texts().toString(), "Annuler cette sortie ?" in screen.texts())
        val reason = "La sortie sera retirée du calendrier de tout le groupe."
        assertTrue(screen.texts().toString(), reason in screen.texts())
        assertTrue(repository.cancelled.isEmpty())

        screen.tap("Garder la sortie")
        assertTrue(repository.cancelled.isEmpty())
        assertTrue(screen.texts().none { it == "Annuler cette sortie ?" })
    }
}

private class RecordingOutings(private val outings: List<PlannedOuting>) : OutingRepository {
    val cancelled = mutableListOf<String>()

    override fun plannedOutings(): Flow<List<PlannedOuting>> = flowOf(outings)

    override fun calendarMeals(): Flow<List<CalendarMeal>> = flowOf(emptyList())

    override suspend fun propose(plannedAt: Long, placeId: String?): String = "s1"

    override suspend fun change(id: String, plannedAt: Long, placeId: String?) = Unit

    override suspend fun answer(id: String, answer: OutingAnswer) = Unit

    override suspend fun cancel(id: String) {
        cancelled += id
    }
}

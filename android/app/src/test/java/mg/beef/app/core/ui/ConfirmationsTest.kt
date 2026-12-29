package mg.beef.app.core.ui

import android.app.Application
import androidx.compose.foundation.layout.Column
import java.io.File
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.CrewExits
import mg.beef.app.feature.crew.ui.CrewPage
import mg.beef.app.feature.goal.domain.Goal
import mg.beef.app.feature.goal.domain.GoalPeriod
import mg.beef.app.feature.goal.domain.GoalPlan
import mg.beef.app.feature.goal.ui.GoalActions
import mg.beef.app.feature.goal.ui.GoalFormContent
import mg.beef.app.feature.goal.ui.GoalsUiState
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.ui.OrderActions
import mg.beef.app.feature.order.ui.OrderScreen
import mg.beef.app.feature.profile.ui.DeleteAccountAction
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.ui.SessionUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Partout la même règle : le bouton plein, en premier, garde ; l'autre détruit. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp")
class ConfirmationsTest {
    @get:Rule
    val screen = ScreenRule()
    private val members = listOf(CrewMember("ana", "Ana"), CrewMember("ben", "Ben"))
    private val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, "ana")
    private val session = SessionUiState(Session.InCrew(crew))
    private var destroyedCount = 0
    private val crewActions = CrewActions({ destroyedCount++ }, { }, { destroyedCount++ }, { })

    /** [destroy] ouvre la question, puis répond oui. */
    private fun assertKeepsFirst(keep: String, destroy: String) {
        screen.tap(destroy)
        val texts = screen.texts()
        assertTrue(texts.toString(), texts.indexOf(keep) in 0..<texts.lastIndexOf(destroy))

        screen.tap(keep)

        assertEquals("Garder ne détruit rien", 0, destroyedCount)
        assertTrue("La question se ferme", keep !in screen.texts())
    }

    @Test
    fun `quitter la bande`() {
        val goals = GoalActions({ _, _ -> }, { })
        val exits = CrewExits({ }, { })
        screen.show { CrewPage(crew, session, crewActions, GoalsUiState(), emptyList(), goals, exits, { }) }
        screen.tap("Modifier")

        assertKeepsFirst("Rester dans le groupe", "Quitter le groupe")
    }

    @Test
    fun `supprimer le compte`() {
        screen.show { DeleteAccountAction(session, crewActions) }

        assertKeepsFirst("Garder mon compte", "Supprimer mon compte")
    }

    @Test
    fun `abandonner une commande`() {
        val order = Order("o1", "ana", "Ana", "p1", "Le Lieu", MealMode.DELIVERY, System.currentTimeMillis())
        val actions = OrderActions({ }, { }, { }, { }, { _, _ -> }, { destroyedCount++ })
        screen.show { OrderScreen(order, actions) }

        assertKeepsFirst("Garder la commande", "Abandonner la commande")
    }

    @Test
    fun `retirer un objectif`() {
        val goal = Goal("g1", GoalPlan.Outings(1, GoalPeriod.MONTH, isWholeCrewRequired = false), progress = null)
        val actions = GoalActions({ _, _ -> }, { destroyedCount++ })
        screen.show { Column { GoalFormContent(goal, listOf(goal), emptyList(), actions) } }

        assertKeepsFirst("Garder l'objectif", "Retirer l'objectif")
    }

    @Test
    fun `aucun écran ne bâtit sa propre question`() {
        val own = File("src/main/java").walk()
            .filter { it.extension == "kt" && "AlertDialog(" in it.readText() }
            .map { it.parentFile.path.substringAfter("mg/beef/app/") }

        assertEquals(setOf("core/ui"), own.toSet())
    }
}

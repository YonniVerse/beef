package mg.beef.app.feature.crew

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.CrewExits
import mg.beef.app.feature.crew.ui.CrewPage
import mg.beef.app.feature.crew.ui.CrewScreen
import mg.beef.app.feature.crew.ui.InvitationNotice
import mg.beef.app.feature.crew.ui.InvitePanel
import mg.beef.app.feature.goal.ui.GoalActions
import mg.beef.app.feature.goal.ui.GoalsUiState
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.Invitation
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.ui.ActionStatus
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val EMPTY_NAME = "Donne un nom à ta bande, 40 caractères au plus."
private const val PENDING = "Des saisies ne sont pas encore envoyées. Attends d'avoir du réseau, puis réessaie."
private const val HAS_CREW = "Tu as déjà une bande"
private const val NOBODY = "Personne n'est encore arrivé. Renvoie le code à ton pote, puis regarde de nouveau."

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h420dp")
class CrewScreensTest {
    @get:Rule
    val screen = ScreenRule()
    private val members = listOf(CrewMember("ana", "Ana"), CrewMember("ben", "Ben"))
    private val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, "ana")
    private val goals = GoalActions({ _, _ -> }, { })
    private var uiState by mutableStateOf(SessionUiState(Session.WithoutCrew))
    private val actions = CrewActions({ }, { }, { }, { uiState = uiState.copy(status = null) })

    @Test
    fun `l'erreur part dès qu'on corrige le champ, et reste sinon`() {
        uiState = uiState.copy(status = ActionStatus(SessionAction.CREATE_CREW, SessionError.INVALID_CREW_NAME))
        screen.show { CrewScreen(uiState, { }, { }, actions) }
        assertTrue(EMPTY_NAME in screen.texts())

        screen.type("Code d'invitation", "B")
        assertTrue("L'erreur parle de l'autre champ", EMPTY_NAME in screen.texts())

        screen.type("Nom de la bande", "L")
        assertFalse(EMPTY_NAME in screen.texts())
    }

    @Test
    fun `avec un code reçu, rejoindre vient avant créer`() {
        screen.show { CrewScreen(uiState, { }, { }, actions, invitedCode = "BEEF 2345") }

        val texts = screen.texts()
        assertTrue(texts.toString(), texts.indexOf("Rejoindre une bande") < texts.indexOf("Créer une bande"))
    }

    @Test
    fun `un lien ouvert avec une bande dit quoi faire, une seule fois`() {
        val invitation = Invitation(checkNotNull(InviteCode.parse("AAAA2222")), isNew = true)
        var session: Session by mutableStateOf(Session.Loading)
        screen.show { InvitationNotice(invitation, session) }
        assertFalse(HAS_CREW in screen.texts())

        session = Session.InCrew(crew)
        screen.settle()
        assertTrue(screen.texts().toString(), HAS_CREW in screen.texts())

        screen.tap("J'ai compris")
        assertFalse(HAS_CREW in screen.texts())
    }

    @Test
    fun `le lien de sa propre bande le dit`() {
        screen.show { InvitationNotice(Invitation(crew.inviteCode, isNew = true), Session.InCrew(crew)) }

        assertTrue(screen.texts().toString(), "Tu es déjà dans cette bande" in screen.texts())
    }

    @Test
    fun `rejoindre par le lien, ou tourner le téléphone, n'affiche rien`() {
        var session: Session by mutableStateOf(Session.WithoutCrew)
        val joined = Invitation(crew.inviteCode, isNew = true)
        val reread = Invitation(crew.inviteCode, isNew = false)
        screen.show {
            InvitationNotice(joined, session)
            InvitationNotice(reread, Session.InCrew(crew))
        }
        session = Session.InCrew(crew)
        screen.settle()

        assertEquals(emptyList<String>(), screen.texts())
    }

    @Test
    fun `chercher un pote qui n'est pas encore arrivé le dit`() {
        uiState = SessionUiState(Session.InCrew(crew))
        val refresh = { uiState = uiState.copy(status = ActionStatus(SessionAction.REFRESH_CREW)) }
        screen.show { InvitePanel(crew, uiState, refresh, actions) }
        assertFalse(NOBODY in screen.texts())

        screen.scrollToEnd()
        screen.tap("Voir si quelqu'un est arrivé")
        assertFalse("La réponse n'est pas là", NOBODY in screen.texts())
        uiState = uiState.copy(status = null)
        screen.settle()

        assertTrue(screen.texts().toString(), NOBODY in screen.texts())
    }

    @Test
    fun `« Réglages » se voit en haut de la page de la bande`() {
        uiState = SessionUiState(Session.InCrew(crew))
        screen.show { CrewPage(crew, uiState, actions, GoalsUiState(), emptyList(), goals, CrewExits({ }, { }), { }) }

        assertTrue(screen.isShown("Réglages"))
        assertTrue(screen.boundsOf("Réglages").top < screen.boundsOf("Ana (toi)").top)
    }

    @Test
    fun `un départ refusé montre sa raison en entier`() {
        uiState = SessionUiState(Session.InCrew(crew))
        screen.show { CrewPage(crew, uiState, actions, GoalsUiState(), emptyList(), goals, CrewExits({ }, { }), { }) }
        screen.scrollToEnd()
        assertTrue(screen.isShown("Quitter la bande"))

        uiState = uiState.copy(status = ActionStatus(SessionAction.LEAVE_CREW, SessionError.ENTRIES_PENDING))
        screen.settle()

        assertTrue(screen.isShown(PENDING))
        assertTrue(screen.boundsOf(PENDING).toString(), screen.boundsOf(PENDING).height >= screen.heightOf(PENDING))
    }
}

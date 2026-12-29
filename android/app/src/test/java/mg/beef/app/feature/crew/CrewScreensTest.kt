package mg.beef.app.feature.crew

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.CrewExits
import mg.beef.app.feature.crew.ui.CrewPage
import mg.beef.app.feature.crew.ui.CrewScreen
import mg.beef.app.feature.crew.ui.InvitationNotice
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
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val EMPTY_NAME = "Donne un nom à ton groupe, 40 caractères au plus."
private const val PENDING = "Des saisies ne sont pas encore envoyées. Attends d'avoir du réseau, puis réessaie."
private const val HAS_CREW = "Tu as déjà un groupe"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h420dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CrewScreensTest {
    @get:Rule
    val screen = ScreenRule()

    @get:Rule
    val folder = TemporaryFolder()
    private val members = listOf(CrewMember("ana", "Ana"), CrewMember("ben", "Ben"))
    private val crew = Crew(
        "c1",
        "Groupe",
        checkNotNull(InviteCode.parse("BEEF2345")),
        true,
        members,
        "ana",
        createdAt = "2026-12-28T10:00:00+00:00",
        creatorId = "ana"
    )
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

        screen.type("Nom du groupe", "L")
        assertFalse(EMPTY_NAME in screen.texts())
    }

    @Test
    fun `avec un code reçu, rejoindre vient avant créer`() {
        screen.show { CrewScreen(uiState, { }, { }, actions, invitedCode = "BEEF 2345") }

        val texts = screen.texts()
        assertTrue(texts.toString(), texts.indexOf("Rejoindre un groupe") < texts.indexOf("Créer un groupe"))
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

        assertTrue(screen.texts().toString(), "Tu es déjà dans ce groupe" in screen.texts())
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
    fun `la page n a plus de section gestion et garde le nom et les reglages dans l en-tete`() {
        var openedSettings = 0
        val exits = CrewExits({ }, { openedSettings++ })
        uiState = SessionUiState(Session.InCrew(crew))
        screen.show { CrewPage(crew, uiState, actions, GoalsUiState(), emptyList(), goals, exits, { }) }

        assertFalse("Gestion" in screen.texts())
        assertTrue(screen.isShown("Membres"))
        assertTrue(screen.boundsOf("Membres").top < screen.boundsOf("Ana (toi)").top)
        assertTrue(screen.isDescribed("Changer le nom"))
        assertTrue(screen.isDescribed("Réglages"))
        val gap = screen.boundsOf("Membres").top - screen.boundsOf("Groupe créé le 28 décembre 2026").bottom
        assertTrue("Écart attendu <= 28px, trouvé $gap", gap in 0f..28f)

        screen.tap("Réglages")
        assertEquals(1, openedSettings)
    }

    @Test
    fun `la photo d un ami s ouvre sans action de modification`() {
        val file = folder.newFile("ben.png")
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val photoCrew = crew.copy(
            members = listOf(CrewMember("ana", "Ana"), CrewMember("ben", "Ben", file.toURI().toString()))
        )
        uiState = SessionUiState(Session.InCrew(photoCrew))
        screen.show {
            CrewPage(photoCrew, uiState, actions, GoalsUiState(), emptyList(), goals, CrewExits({ }, { }), { })
        }

        screen.scrollTo("Ben")
        screen.tap("Ben")
        assertTrue(screen.isDescribed("Fermer"))
        assertFalse("Changer la photo" in screen.texts())
    }

    @Test
    fun `un départ refusé montre sa raison en entier`() {
        uiState = SessionUiState(Session.InCrew(crew))
        screen.show { CrewPage(crew, uiState, actions, GoalsUiState(), emptyList(), goals, CrewExits({ }, { }), { }) }
        screen.scrollToEnd()
        assertTrue(screen.isShown("Quitter le groupe"))

        uiState = uiState.copy(status = ActionStatus(SessionAction.LEAVE_CREW, SessionError.ENTRIES_PENDING))
        screen.settle()

        assertTrue(screen.isShown(PENDING))
        assertTrue(screen.boundsOf(PENDING).toString(), screen.boundsOf(PENDING).height >= screen.heightOf(PENDING))
    }

    @Test
    fun `la page montre la date et le créateur peut retirer un autre membre`() {
        uiState = SessionUiState(Session.InCrew(crew))
        screen.show { CrewPage(crew, uiState, actions, GoalsUiState(), emptyList(), goals, CrewExits({ }, { }), { }) }

        assertTrue(screen.isShown("Groupe créé le 28 décembre 2026"))
        screen.scrollTo("Ben")
        assertFalse(screen.isDescribed("Retirer Ana du groupe"))
        assertTrue(screen.isDescribed("Retirer Ben du groupe"))
        screen.tap("Retirer")
        assertTrue(screen.isShown("Retirer Ben du groupe ?"))
        assertTrue(screen.texts().toString().contains("Le code d'invitation changera."))
    }

    @Test
    fun `un membre qui n'est pas créateur ne voit pas le retrait`() {
        val memberCrew = crew.copy(selfId = "ben")
        uiState = SessionUiState(Session.InCrew(memberCrew))
        screen.show {
            CrewPage(memberCrew, uiState, actions, GoalsUiState(), emptyList(), goals, CrewExits({ }, { }), { })
        }

        assertTrue(screen.isDescribed("Changer le nom"))
        assertFalse(screen.texts().any { it.startsWith("Retirer") })
    }
}

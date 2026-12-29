package mg.beef.app.feature.crew

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.time.LocalDateTime
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.album.domain.AlbumPhoto
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.CrewExits
import mg.beef.app.feature.crew.ui.CrewPage
import mg.beef.app.feature.crew.ui.CrewScreen
import mg.beef.app.feature.crew.ui.InvitationNotice
import mg.beef.app.feature.goal.ui.GoalActions
import mg.beef.app.feature.goal.ui.GoalsUiState
import mg.beef.app.feature.profile.domain.CrewFigures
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
    fun `la page montre les amis, et garde ce qui gère la bande derrière Modifier`() {
        var openedProfile = 0
        uiState = SessionUiState(Session.InCrew(crew))
        show(crew, CrewExits({ openedProfile++ }, { }))

        assertTrue(screen.isShown("Ensemble depuis le 28 décembre 2026"))
        assertTrue(listOf("Toi", "Ben", "Inviter").all(screen::isShown))
        assertFalse(screen.texts().any { it.startsWith("Retirer") || it == "Quitter le groupe" })
        screen.tap("Toi")
        assertEquals(1, openedProfile)

        screen.tap("Modifier")
        assertTrue(screen.isShown("Modifier le groupe"))
        assertTrue("Quitter le groupe" in screen.texts())
    }

    @Test
    fun `la place vide donne le code à partager`() {
        uiState = SessionUiState(Session.InCrew(crew))
        show(crew)

        screen.tap("Inviter")

        assertTrue(screen.isShown(crew.inviteCode.displayed))
        assertTrue("Partager le code" in screen.texts())
    }

    @Test
    fun `les souvenirs résument la bande et mènent à l'album`() {
        var openedAlbum = 0
        val photo = AlbumPhoto("f1", "m1", "ana", "file:/absente.jpg", "", isMine = true)
        val meal = MealPhotos("m1", "K-Bar", LocalDateTime.of(2026, 12, 24, 19, 0), listOf(photo))
        uiState = SessionUiState(Session.InCrew(crew))
        val goalsState = GoalsUiState(figures = CrewFigures(3, 1, 2, 1), meals = listOf(meal))
        show(crew, CrewExits({ }, { openedAlbum++ }), goalsState)

        screen.scrollTo("Vos souvenirs")
        assertTrue(screen.texts().toString(), "3 repas ensemble" in screen.texts())
        assertTrue("1 plat goûté dans 2 lieux, et 1 photo." in screen.texts())
        screen.tap("Album")
        assertEquals(1, openedAlbum)
    }

    private fun show(shown: Crew, exits: CrewExits = CrewExits({ }, { }), state: GoalsUiState = GoalsUiState()) =
        screen.show { CrewPage(shown, uiState, actions, state, emptyList(), goals, exits, { }) }

    @Test
    fun `la photo d un ami s ouvre sans action de modification`() {
        val file = folder.newFile("ben.png")
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val photoCrew = crew.copy(
            members = listOf(CrewMember("ana", "Ana"), CrewMember("ben", "Ben", file.toURI().toString()))
        )
        uiState = SessionUiState(Session.InCrew(photoCrew))
        show(photoCrew)

        screen.scrollTo("Ben")
        screen.tap("Ben")
        assertTrue(screen.isDescribed("Fermer"))
        assertFalse("Changer la photo" in screen.texts())
    }

    @Test
    @Config(qualifiers = "w393dp-h786dp")
    fun `un départ refusé montre sa raison en entier`() {
        uiState = SessionUiState(Session.InCrew(crew))
        show(crew)
        screen.tap("Modifier")
        assertTrue(screen.isShown("Quitter le groupe"))

        uiState = uiState.copy(status = ActionStatus(SessionAction.LEAVE_CREW, SessionError.ENTRIES_PENDING))
        screen.settle()
        screen.scrollToEnd()

        assertTrue(screen.isShown(PENDING))
        assertTrue(screen.boundsOf(PENDING).toString(), screen.boundsOf(PENDING).height >= screen.heightOf(PENDING))
    }

    @Test
    @Config(qualifiers = "w393dp-h786dp")
    fun `le créateur peut retirer un autre membre, après confirmation`() {
        uiState = SessionUiState(Session.InCrew(crew))
        show(crew)

        screen.tap("Modifier")
        assertFalse(screen.isDescribed("Retirer Ana du groupe"))
        screen.tap("Retirer Ben du groupe")
        assertTrue(screen.isShown("Retirer Ben du groupe ?"))
        assertTrue(screen.texts().toString().contains("Le code d'invitation changera."))
    }

    @Test
    fun `un membre qui n'est pas créateur ne voit pas le retrait`() {
        val memberCrew = crew.copy(selfId = "ben")
        uiState = SessionUiState(Session.InCrew(memberCrew))
        show(memberCrew)

        screen.tap("Modifier")
        assertTrue(screen.isShown("Modifier le groupe"))
        assertFalse(screen.texts().any { it.startsWith("Retirer") })
    }
}

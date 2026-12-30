package mg.beef.app.feature.profile

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import mg.beef.app.core.domain.GalleryCopies
import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.core.ui.theme.ColorTheme
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.meal.FakePhotoImports
import mg.beef.app.feature.meal.ui.PhotoImportViewModel
import mg.beef.app.feature.notification.domain.AlertState
import mg.beef.app.feature.profile.domain.FavoriteDish
import mg.beef.app.feature.profile.ui.IdentityActions
import mg.beef.app.feature.profile.ui.ProfileActions
import mg.beef.app.feature.profile.ui.ProfilePart
import mg.beef.app.feature.profile.ui.ProfileScreen
import mg.beef.app.feature.profile.ui.ProfileUiState
import mg.beef.app.feature.profile.ui.SettingsActions
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.ui.SessionUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val COPY = "Copier dans la galerie"
private const val SILENT = "Notifications silencieuses"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h600dp")
class ProfileScreenTest {
    @get:Rule
    val screen = ScreenRule()
    private val crew =
        Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, listOf(CrewMember("ana", "Ana")), "ana")
    private var allowCount = 0
    private var aboutCount = 0
    private var settingsCount = 0
    private var tastesCount = 0
    private val openedMeals = mutableListOf<String>()
    private var uiState by mutableStateOf(ProfileUiState())

    private fun show(start: ProfilePart, isLoaded: Boolean = true) {
        val crewActions = CrewActions({ }, { }, { }, { })
        val onCopy = { isKept: Boolean ->
            uiState = uiState.copy(galleryCopies = if (isKept) GalleryCopies.KEPT else GalleryCopies.SKIPPED)
        }
        val onTheme = { theme: ThemeChoice -> uiState = uiState.copy(theme = theme) }
        val onColors = { colors: ColorTheme -> uiState = uiState.copy(colors = colors) }
        val settings = SettingsActions(
            { _, _ -> },
            onTheme,
            onColors,
            onCopy,
            onAllowAlerts = { allowCount++ },
            onSilence = { uiState = uiState.copy(isSilent = it) }
        )
        val actions = ProfileActions(
            { },
            IdentityActions({ }, { _, _ -> }, { }, { tastesCount++ }),
            settings,
            { openedMeals += it },
            { aboutCount++ },
            { settingsCount++ }
        )
        val imports = PhotoImportViewModel(SavedStateHandle(), FakePhotoImports())
        screen.show {
            ProfileScreen(crew, SessionUiState(Session.InCrew(crew)), uiState, crewActions, actions, start, imports)
        }
        if (isLoaded) {
            uiState = uiState.copy(mutedTopics = emptySet())
            screen.settle()
        }
    }

    @Test
    fun `le texte des notifications suit ce que le téléphone permet`() {
        show(ProfilePart.NOTIFICATIONS)
        assertTrue("Elles arrivent dans l'app, sans faire sonner ton téléphone." in screen.texts())

        uiState = uiState.copy(alerts = AlertState.ALLOWED)
        screen.settle()
        assertTrue("Elles arrivent même quand Beef est fermé." in screen.texts())

        uiState = uiState.copy(alerts = AlertState.NOT_ASKED)
        screen.settle()
        screen.tap("Recevoir les notifications")
        uiState = uiState.copy(alerts = AlertState.REFUSED)
        screen.settle()
        assertTrue("Ton téléphone les bloque. Tu les retrouves dans l'app." in screen.texts())
        screen.tap("Ouvrir les réglages du téléphone")
        assertEquals(2, allowCount)
    }

    @Test
    fun `le silence se choisit, si le téléphone laisse passer les notifications`() {
        show(ProfilePart.NOTIFICATIONS)
        assertFalse(SILENT in screen.texts())

        uiState = uiState.copy(alerts = AlertState.ALLOWED)
        screen.settle()
        screen.tap(SILENT)
        assertTrue(uiState.isSilent)
        screen.tap(SILENT)
        assertFalse(uiState.isSilent)
    }

    @Test
    fun `les trois thèmes se choisissent, et l'état choisi se lit`() {
        show(ProfilePart.SETTINGS)
        assertTrue(screen.isShown("Apparence"))
        assertEquals("Téléphone", screen.selectedTexts().first())

        screen.tap("Sombre")
        assertEquals("Sombre", screen.selectedTexts().first())

        screen.tap("Clair")
        assertEquals("Clair", screen.selectedTexts().first())
    }

    @Test
    fun `chaque thème de couleurs se choisit par son nom, sans toucher à la luminosité`() {
        show(ProfilePart.SETTINGS)
        assertEquals(listOf("Téléphone", "Braise"), screen.selectedTexts())

        ColorTheme.entries.reversed().forEach { theme ->
            screen.tap(theme.label)

            assertEquals(listOf("Téléphone", theme.label), screen.selectedTexts())
        }
    }

    @Test
    @Config(qualifiers = "w393dp-h786dp")
    fun `la copie dans la galerie se change, et ne se propose que si le téléphone le permet`() {
        show(ProfilePart.SETTINGS)
        assertFalse(COPY in screen.texts())

        uiState = uiState.copy(galleryCopies = GalleryCopies.UNDECIDED)
        screen.settle()
        screen.scrollTo(COPY)
        screen.tap(COPY)
        assertEquals(GalleryCopies.KEPT, uiState.galleryCopies)
        screen.tap(COPY)
        assertEquals(GalleryCopies.SKIPPED, uiState.galleryCopies)
    }

    @Test
    fun `chaque entrée affiche son titre et sa catégorie`() {
        show(ProfilePart.TOP)
        assertTrue(screen.isShown("Ana"))
        assertFalse("Apparence" in screen.texts())
        screen.tap("Réglages")
        assertEquals(1, settingsCount)

        show(ProfilePart.SETTINGS)
        assertTrue(screen.isShown("Réglages"))
        assertFalse("Ana" in screen.texts())
        assertFalse("Changer la photo" in screen.texts())

        uiState = uiState.copy(mutedTopics = null)
        show(ProfilePart.NOTIFICATIONS, isLoaded = false)
        assertTrue(screen.isShown("Réglages"))
        assertTrue(screen.isShown("Notifications"))
        assertTrue(screen.isShown("Tes choix arriveront avec le réseau."))
    }

    @Test
    fun `mes goûts s'ouvrent depuis mon profil`() {
        show(ProfilePart.TOP)
        screen.tap("Tes goûts")
        assertEquals(1, tastesCount)
    }

    @Test
    fun `la ligne a propos ouvre son ecran`() {
        show(ProfilePart.SETTINGS)

        screen.scrollTo("À propos")
        screen.tap("À propos")

        assertEquals(1, aboutCount)
    }

    @Test
    fun `le plat préféré se montre avec sa note et ouvre son repas`() {
        uiState = uiState.copy(favorite = FavoriteDish("Reine", "Su e Giù", 5, "m1", photo = null))
        show(ProfilePart.TOP)

        screen.scrollTo("Reine")
        assertTrue(screen.isShown("Su e Giù, tu lui as mis 5"))
        screen.tap("Reine")
        assertEquals(listOf("m1"), openedMeals)
    }
}

package mg.beef.app.feature.profile

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.core.ui.theme.ColorTheme
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.profile.ui.DisplayActions
import mg.beef.app.feature.profile.ui.ProfileActions
import mg.beef.app.feature.profile.ui.ProfilePart
import mg.beef.app.feature.profile.ui.ProfileScreen
import mg.beef.app.feature.profile.ui.ProfileUiState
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

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h600dp")
class ProfileScreenTest {
    @get:Rule
    val screen = ScreenRule()
    private val crew =
        Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, listOf(CrewMember("ana", "Ana")), "ana")
    private var uiState by mutableStateOf(ProfileUiState())

    private fun show(start: ProfilePart) {
        val crewActions = CrewActions({ }, { }, { }, { })
        val onTheme = { theme: ThemeChoice -> uiState = uiState.copy(theme = theme) }
        val onColors = { colors: ColorTheme -> uiState = uiState.copy(colors = colors) }
        val actions = ProfileActions({ }, { }, { _, _ -> }, DisplayActions(onTheme, onColors), { }, { })
        screen.show { ProfileScreen(crew, SessionUiState(Session.InCrew(crew)), uiState, crewActions, actions, start) }
        // Comme dans l'app, les réglages arrivent une fois la page affichée : elle défile alors.
        uiState = uiState.copy(mutedTopics = emptySet())
        screen.settle()
    }

    @Test
    fun `les trois thèmes se choisissent, et l'état choisi se lit`() {
        show(ProfilePart.SETTINGS)
        assertTrue(screen.isShown("Apparence"))
        assertEquals("Comme le téléphone", screen.selectedTexts().first())

        screen.tap("Sombre")
        assertEquals("Sombre", screen.selectedTexts().first())

        screen.tap("Clair")
        assertEquals("Clair", screen.selectedTexts().first())
    }

    @Test
    fun `chaque thème de couleurs se choisit par son nom, sans toucher à la luminosité`() {
        show(ProfilePart.SETTINGS)
        assertEquals(listOf("Comme le téléphone", "Classique"), screen.selectedTexts())

        ColorTheme.entries.reversed().forEach { theme ->
            screen.tap(theme.label)

            assertEquals(listOf("Comme le téléphone", theme.label), screen.selectedTexts())
        }
    }

    @Test
    fun `chaque entrée ouvre sa catégorie`() {
        show(ProfilePart.NOTIFICATIONS)

        assertTrue(screen.isShown("Notifications"))
        assertTrue(screen.isShown("Repas à noter"))
    }
}

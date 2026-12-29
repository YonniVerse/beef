package mg.beef.app.feature.crew

import android.app.Application
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.flowOf
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.crew.ui.ArrivalMoment
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.InvitePanel
import mg.beef.app.feature.crew.ui.WaitingSign
import mg.beef.app.feature.crew.ui.WaitingStrip
import mg.beef.app.feature.crew.ui.WaitingViewModel
import mg.beef.app.feature.navigation.TooFewDialog
import mg.beef.app.feature.navigation.WatchArrivals
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.ui.SessionUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val AFTER = "Dessous"
private const val WAITING = "En attente d'une deuxième personne"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp")
class WaitingScreensTest {
    @get:Rule
    val screen = ScreenRule()
    private var sign by mutableStateOf(WaitingSign.WAITING)
    private var exploredCount = 0
    private val session = SessionUiState(Session.InCrew(aloneCrew))
    private val actions = CrewActions({ }, { }, { }, { })

    private fun showPanel() = screen.show {
        Column(Modifier.padding(horizontal = 20.dp)) {
            InvitePanel(aloneCrew, session, sign, { exploredCount++ }, actions)
            Text(AFTER)
        }
    }

    /** Position de ce qui suit, pour chaque état de l'attente. */
    private fun placesBelow(): Set<Float> = WaitingSign.entries.map {
        sign = it
        screen.settle()
        screen.boundsOf(AFTER).top
    }.toSet()

    @Test
    fun `l'écran vérifie seul, s'arrête en arrière-plan et reprend au retour`() {
        val server = WaitingServer()
        val owner = ScreenOwner()
        val viewModel = WaitingViewModel(server, FakeMemory(), flowOf(true))
        screen.show { CompositionLocalProvider(LocalLifecycleOwner provides owner) { WatchArrivals(viewModel) } }
        repeat(5) { screen.settle() }
        assertTrue("${server.checkCount} vérifications", server.checkCount >= 2)

        owner.lifecycle.currentState = Lifecycle.State.CREATED
        screen.settle()
        val stoppedAt = server.checkCount
        repeat(5) { screen.settle() }
        assertEquals("Rien en arrière-plan", stoppedAt, server.checkCount)

        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        screen.settle()
        assertEquals("Tout de suite au retour", stoppedAt + 1, server.checkCount)
    }

    @Test
    fun `la ligne d'attente garde sa hauteur quoi qu'elle dise`() {
        showPanel()

        assertEquals(1, placesBelow().size)
        assertTrue(
            screen.texts().toString(),
            screen.isShown("Beef ne répond pas. Nouvel essai automatique.")
        )
    }

    @Test
    fun `en grand texte aussi, dans le panneau et sur l'accueil`() {
        RuntimeEnvironment.setFontScale(2f)
        showPanel()
        assertEquals(1, placesBelow().size)

        screen.show {
            Column {
                WaitingStrip(sign, { })
                Text(AFTER)
            }
        }
        assertEquals(1, placesBelow().size)
        assertTrue(screen.boundsOf(AFTER).top > 0)
    }

    @Test
    fun `un seul bouton, et plus rien à demander`() {
        showPanel()

        val texts = screen.texts()
        val order = listOf(WAITING, "BEEF 2345", "Partager le code", "Découvrir les restaurants", "Quitter le groupe")
        assertEquals(texts.toString(), order, texts.filter { it in order })
        assertFalse(texts.any { it.startsWith("Voir si") })
        screen.tap("Découvrir les restaurants")
        assertEquals(1, exploredCount)
    }

    @Test
    fun `un appui sur le code le copie et le dit sans rien bouger`() {
        showPanel()
        val before = screen.boundsOf(AFTER)

        screen.tap("BEEF 2345")

        val clipboard = RuntimeEnvironment.getApplication().getSystemService(ClipboardManager::class.java)
        assertEquals("BEEF2345", clipboard.primaryClip?.getItemAt(0)?.text.toString())
        assertTrue(screen.texts().toString(), screen.isShown("Code copié"))
        assertEquals(before, screen.boundsOf(AFTER))
    }

    @Test
    fun `sur l'accueil, l'attente tient en une ligne et rouvre l'invitation`() {
        var inviteCount = 0
        screen.show { WaitingStrip(sign, { inviteCount++ }) }
        assertTrue(screen.isShown(WAITING))

        screen.tap("Inviter")

        assertEquals(1, inviteCount)
    }

    @Test
    fun `une action fermée dit pourquoi et propose d'inviter`() {
        var inviteCount = 0
        screen.show { TooFewDialog({ }) { inviteCount++ } }
        assertTrue(screen.texts().toString(), screen.isShown("Il faut être deux"))

        screen.tap("Inviter quelqu'un")

        assertEquals(1, inviteCount)
    }

    @Test
    fun `le pote arrivé est nommé, puis l'accueil revient seul`() {
        var shownCount = 0
        var endCount = 0
        val crew = crewWith("Chloé")
        screen.show { Box { ArrivalMoment(crew.members.drop(1), crew, { shownCount++ }, { endCount++ }) } }
        assertTrue(screen.texts().toString(), "Chloé est là" in screen.texts())
        assertEquals(1, shownCount)

        repeat(3) { screen.settle() }

        assertEquals(1, endCount)
    }

    @Test
    fun `deux potes arrivés ensemble sont nommés tous les deux`() {
        val crew = crewWith("Chloé", "Ben")
        screen.show { ArrivalMoment(crew.members.drop(1), crew, { }, { }) }

        assertTrue(screen.texts().toString(), "Chloé et Ben sont là" in screen.texts())
    }
}

/** Un écran qu'on cache et qu'on montre à la main. */
private class ScreenOwner : LifecycleOwner {
    override val lifecycle = LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
}

package mg.beef.app.feature.update

import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.update.data.InstallPhase
import mg.beef.app.feature.update.data.InstallState
import mg.beef.app.feature.update.data.UpdateState
import mg.beef.app.feature.update.domain.Release
import mg.beef.app.feature.update.domain.UpdateDecision
import mg.beef.app.feature.update.ui.UpdateStrip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val LATER = "Plus tard"
private const val INSTALL = "Mettre à jour"
private const val WILL_CLOSE = "Android ferme Beef pour l'installer. Rouvre-le ensuite."

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w393dp-h786dp")
// Sans le vrai dessin, chaque lettre mesure un pixel.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UpdateStripTest {
    @get:Rule
    val screen = ScreenRule()

    private val release = Release("1.6.0", 10, "2026-12-30", listOf("Nouveauté"))
    private val postponed = mutableListOf<Int>()

    private fun show(decision: UpdateDecision, installation: InstallState = InstallState()) = screen.show {
        UpdateStrip(UpdateState(decision, listOf(release)), installation, { }, { postponed += it })
    }

    @Test
    fun `plus tard tient sur une ligne a cote du bouton et repousse la version`() {
        show(UpdateDecision.Available(release))

        val later = screen.boundsOf(LATER)
        assertTrue("$later", later.width > later.height)
        assertTrue(later.left > screen.boundsOf(INSTALL).right)

        screen.tap(LATER)
        assertEquals(listOf(10), postponed)
    }

    @Test
    fun `en grand texte plus tard passe sous le bouton`() {
        RuntimeEnvironment.setFontScale(2f)
        show(UpdateDecision.Available(release))

        val later = screen.boundsOf(LATER)
        assertTrue("$later", later.width > later.height)
        assertTrue(later.top > screen.boundsOf(INSTALL).bottom)
    }

    @Test
    fun `une version devenue obligatoire ne se repousse pas`() {
        show(UpdateDecision.Minimum(release))

        assertTrue(screen.isShown(INSTALL))
        assertFalse(screen.isShown(LATER))
    }

    @Test
    fun `pendant le telechargement on previent que l app va se fermer`() {
        show(UpdateDecision.Available(release), InstallState(release, InstallPhase.Downloading(45)))

        assertTrue(screen.isShown(WILL_CLOSE))
    }
}

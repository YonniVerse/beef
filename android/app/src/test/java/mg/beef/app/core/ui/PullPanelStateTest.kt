package mg.beef.app.core.ui

import android.app.Application
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp-mdpi")
class PullPanelStateTest : PullPanelStage() {
    @Test
    fun `retour replie, une seule fois`() {
        show(PanelStop.FULL)
        screen.pressBack()

        assertAt(PanelStop.SUMMARY, SUMMARY_TOP)
    }

    @Test
    fun `sans animations, il se pose d'un coup`() {
        setMotionScale(0f)
        show()
        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).lift()
        repeat(2) { screen.frame(16) }

        assertAt(PanelStop.HALF, HALF_TOP)
    }

    @Test
    fun `TalkBack dit où en est le panneau, l'ouvre et le replie`() {
        show()
        val folded = screen.semanticsOf(PANEL)
        assertEquals("Replié", folded[SemanticsProperties.StateDescription])
        assertFalse(SemanticsActions.Collapse in folded)

        checkNotNull(folded[SemanticsActions.Expand].action).invoke()
        screen.settle()
        val half = screen.semanticsOf(PANEL)
        assertEquals("À moitié ouvert", half[SemanticsProperties.StateDescription])

        checkNotNull(half[SemanticsActions.Expand].action).invoke()
        screen.settle()
        val full = screen.semanticsOf(PANEL)
        assertEquals("Ouvert en entier", full[SemanticsProperties.StateDescription])
        assertFalse(SemanticsActions.Expand in full)

        checkNotNull(full[SemanticsActions.Collapse].action).invoke()
        screen.settle()
        assertAt(PanelStop.HALF, HALF_TOP)
    }

    @Test
    fun `l'arrêt survit à la rotation et à une fenêtre plus basse`() {
        val saved = with(PullPanelState.Saver) { SaverScope { true }.save(PullPanelState(PanelStop.HALF)) }
        assertEquals(PanelStop.HALF, PullPanelState.Saver.restore(checkNotNull(saved))?.stop)

        show(PanelStop.HALF)
        height = 600.dp
        screen.settle()
        assertAt(PanelStop.HALF, 600 * 0.42f)
    }

    @Test
    fun `trop bas pour s'arrêter à moitié, il s'ouvre en entier`() {
        show(PanelStop.HALF)
        height = 260.dp
        screen.settle()

        assertAt(PanelStop.FULL, 0f)
    }

    @Test
    fun `suivre le doigt ne recompose ni ne remesure le contenu`() {
        show()
        val finger = screen.press("Résumé").slide(-SLOP - 10f)
        compositionCount = 0
        measureCount = 0

        finger.slide(-200f, steps = 20)

        assertEquals(0, compositionCount)
        assertEquals(0, measureCount)
    }
}

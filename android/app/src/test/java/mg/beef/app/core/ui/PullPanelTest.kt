package mg.beef.app.core.ui

import android.animation.ValueAnimator
import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val HEIGHT = 786
private const val HANDLE = 20
private const val HEADER = 60
private const val SUMMARY_TOP = (HEIGHT - HEADER - HANDLE).toFloat()
private const val HALF_TOP = HEIGHT * 0.42f

/** Distance perdue avant qu'Android ne reconnaisse un glissement. */
private const val SLOP = 16f
private const val PANEL = "Panneau"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp-mdpi")
class PullPanelTest {
    @get:Rule
    val screen = ScreenRule()
    private var state = PullPanelState()
    private var height by mutableStateOf(HEIGHT.dp)
    private var compositionCount = 0
    private var measureCount = 0

    @After
    fun allowMotion() = setMotionScale(1f)

    private fun setMotionScale(scale: Float) {
        ValueAnimator::class.java.getMethod("setDurationScale", Float::class.java).invoke(null, scale)
    }

    private fun show(stop: PanelStop = PanelStop.SUMMARY, lineCount: Int = 60) {
        state = PullPanelState(stop)
        screen.show {
            val scope = rememberCoroutineScope()
            BackHandler(state.stop != PanelStop.SUMMARY) { scope.launch { state.goTo(PanelStop.SUMMARY) } }
            val header = Modifier.height(HEADER.dp).fillMaxWidth().layout { measurable, constraints ->
                measureCount++
                val placed = measurable.measure(constraints)
                layout(placed.width, placed.height) { placed.place(0, 0) }
            }
            val parts = PanelParts(
                header = {
                    SideEffect { compositionCount++ }
                    Box(header) {
                        Text("Résumé")
                        Text("Ouvrir", Modifier.pressable({ scope.launch { state.goTo(PanelStop.FULL) } }))
                    }
                },
                footer = { Text("Pied", Modifier.height(70.dp)) },
                list = {
                    LazyColumn {
                        items((1..lineCount).toList(), key = { it }, contentType = { "line" }) {
                            Text("Ligne $it", Modifier.height(68.dp).fillMaxWidth())
                        }
                    }
                }
            )
            PullPanel(state, PANEL, parts, Modifier.height(height))
        }
    }

    /** Haut du panneau, lu là où le résumé est posé. */
    private fun top() = screen.boundsOf("Résumé").top - HANDLE

    private fun assertAt(stop: PanelStop, top: Float) {
        assertEquals(stop, state.stop)
        assertEquals(top, top(), 1f)
    }

    @Test
    fun `replié, seul le résumé dépasse`() {
        show()

        assertAt(PanelStop.SUMMARY, SUMMARY_TOP)
        assertFalse(screen.isShown("Pied"))
        assertFalse(screen.isShown("Ligne 1"))
    }

    @Test
    fun `à moitié, la liste et le pied se voient`() {
        show(PanelStop.HALF)

        assertAt(PanelStop.HALF, HALF_TOP)
        assertEquals(HEIGHT.toFloat(), screen.boundsOf("Pied").bottom, 1f)
        assertTrue(screen.isShown("Ligne 1"))
    }

    @Test
    fun `le panneau reste sous le doigt au pixel près`() {
        show()
        val finger = screen.press("Résumé").slide(-SLOP - 10f)
        val before = top()

        finger.slide(-37f)
        assertEquals(before - 37f, top(), 0.5f)
        finger.slide(+21f)
        assertEquals(before - 16f, top(), 0.5f)
    }

    @Test
    fun `lâché sans élan, il va à l'arrêt le plus proche`() {
        show()
        screen.press("Résumé").slide(-SLOP - 250f, steps = 10).rest(200).lift()
        screen.settle()
        assertAt(PanelStop.HALF, HALF_TOP)

        screen.press("Résumé").slide(+SLOP + 100f, steps = 10).rest(200).lift()
        screen.settle()
        assertAt(PanelStop.HALF, HALF_TOP)
    }

    @Test
    fun `une pichenette va à l'arrêt suivant dans son sens`() {
        show()
        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).lift()
        screen.settle()
        assertAt(PanelStop.HALF, HALF_TOP)

        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).lift()
        screen.settle()
        assertAt(PanelStop.FULL, 0f)

        screen.press("Résumé").slide(+SLOP + 40f, steps = 3).lift()
        screen.settle()
        assertAt(PanelStop.HALF, HALF_TOP)
    }

    @Test
    fun `un doigt arrêté avant de se lever ne lance rien`() {
        show()
        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).rest(200).lift()
        screen.settle()

        assertAt(PanelStop.SUMMARY, SUMMARY_TOP)
    }

    @Test
    fun `on le rattrape en plein mouvement, puis il suit le doigt`() {
        show()
        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).lift()
        repeat(6) { screen.frame(16) }
        val caught = top()
        assertTrue("En plein mouvement : $caught", caught in HALF_TOP + 10..SUMMARY_TOP - 60)

        val finger = screen.press("Résumé").rest(16)
        val held = top()
        finger.rest(200)
        assertEquals(held, top(), 0.5f)
        finger.slide(+SLOP + 10f)
        val before = top()
        finger.slide(+30f)
        assertEquals(before + 30f, top(), 0.5f)
    }

    @Test
    fun `rattrapé puis lâché sans bouger, il finit à un arrêt`() {
        show()
        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).lift()
        repeat(6) { screen.frame(16) }
        screen.press("Résumé").rest(100).lift()
        screen.settle()

        assertTrue(top() == HALF_TOP || top() == SUMMARY_TOP || top() == 0f)
        assertTrue(state.isAtStop())
    }

    @Test
    fun `un bouton touché en plein mouvement répond`() {
        show()
        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).lift()
        repeat(4) { screen.frame(16) }
        screen.tap("Ouvrir")

        assertAt(PanelStop.FULL, 0f)
    }

    @Test
    fun `le même doigt ouvre le panneau puis fait défiler la liste`() {
        show(PanelStop.HALF)
        val finger = screen.press("Ligne 4").slide(-SLOP - HALF_TOP + 20f, steps = 10)
        assertTrue(top() > 0f)
        assertTrue(screen.isShown("Ligne 1"))

        finger.slide(-120f, steps = 4)
        assertEquals(0f, top(), 0.5f)
        assertFalse(screen.isShown("Ligne 1"))

        finger.rest(200).lift()
        screen.settle()
        assertAt(PanelStop.FULL, 0f)
        assertFalse("La liste reste où on l'a laissée", screen.isShown("Ligne 1"))
    }

    @Test
    fun `lâchée avec de l'élan, la liste continue après le panneau`() {
        show(PanelStop.HALF)
        val finger = screen.press("Ligne 4").slide(-SLOP - HALF_TOP - 80f, steps = 6)
        val released = screen.boundsOf("Ligne 6").top
        finger.lift()
        screen.settle()

        assertAt(PanelStop.FULL, 0f)
        assertTrue(!screen.texts().contains("Ligne 6") || screen.boundsOf("Ligne 6").top < released - 50f)
    }

    @Test
    fun `en haut de la liste, tirer vers le bas redescend le panneau`() {
        show(PanelStop.FULL)
        val finger = screen.press("Ligne 2").slide(+SLOP + 100f, steps = 5)
        assertEquals(100f, top(), 1f)

        finger.slide(+60f, steps = 3).lift()
        screen.settle()
        assertAt(PanelStop.HALF, HALF_TOP)
    }

    @Test
    fun `une liste déjà défilée remonte d'abord, puis le panneau descend`() {
        show(PanelStop.FULL)
        screen.press("Ligne 5").slide(-SLOP - 100f, steps = 5).rest(200).lift()
        screen.settle()
        val finger = screen.press("Ligne 5").slide(+SLOP + 60f, steps = 5)
        assertEquals(0f, top(), 0.5f)

        finger.slide(+100f, steps = 5)
        assertEquals(60f, top(), 1.5f)
        finger.rest(200).lift()
        screen.settle()
        assertAt(PanelStop.FULL, 0f)
    }

    @Test
    fun `une liste trop courte pour défiler entraîne aussi le panneau`() {
        show(PanelStop.HALF, lineCount = 2)
        screen.press("Ligne 1").slide(-SLOP - 40f, steps = 3).lift()
        screen.settle()

        assertAt(PanelStop.FULL, 0f)
    }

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

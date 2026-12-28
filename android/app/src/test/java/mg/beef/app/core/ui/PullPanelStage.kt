package mg.beef.app.core.ui

import android.animation.ValueAnimator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule

internal const val HEIGHT = 786
internal const val HANDLE = 20
internal const val HEADER = 60
internal const val SUMMARY_TOP = (HEIGHT - HEADER - HANDLE).toFloat()
internal const val HALF_TOP = HEIGHT * 0.42f

/** Distance perdue avant qu'Android ne reconnaisse un glissement. */
internal const val SLOP = 16f
internal const val PANEL = "Panneau"

/** Un panneau d'essai aux mesures connues, partagé par les tests du geste et ceux des arrêts. */
abstract class PullPanelStage {
    @get:Rule
    val screen = ScreenRule()
    protected var state = PullPanelState()
    protected var height by mutableStateOf(HEIGHT.dp)
    protected var compositionCount = 0
    protected var measureCount = 0

    @After
    fun allowMotion() = setMotionScale(1f)

    protected fun setMotionScale(scale: Float) {
        ValueAnimator::class.java.getMethod("setDurationScale", Float::class.java).invoke(null, scale)
    }

    protected fun show(stop: PanelStop = PanelStop.SUMMARY, lineCount: Int = 60) {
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
    protected fun top() = screen.boundsOf("Résumé").top - HANDLE

    protected fun assertAt(stop: PanelStop, top: Float) {
        assertEquals(stop, state.stop)
        assertEquals(top, top(), 1f)
    }
}

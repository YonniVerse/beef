package mg.beef.app.feature.meal.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.hapticfeedback.HapticFeedback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.confirm
import mg.beef.app.core.ui.tick

private const val FIRST_CARD_MILLIS = 220L
private const val BETWEEN_CARDS_MILLIS = 540L

/** L'avis le plus éloigné du mien se fait attendre. */
private const val BEFORE_LAST_MILLIS = 420L

/** Le silence avant la moyenne est le plus long. */
private const val BEFORE_AVERAGE_MILLIS = 660L

private const val FRAMES_TO_SETTLE = 3

enum class RevealPhase { WAITING, RUNNING, DONE }

/**
 * Les visages rejoignent leur note l'un après l'autre, puis la moyenne arrive. Un toucher montre tout.
 */
@Stable
class RevealTimeline(
    private val scope: CoroutineScope,
    private val haptics: HapticFeedback,
    count: Int,
    private val onSeen: () -> Unit
) {
    var phase by mutableStateOf(RevealPhase.WAITING)
        private set

    /** De 0, assis à table, à 1, posé sur sa note. */
    val turns = List(count) { Animatable(0f) }
    val average = Animatable(0f)

    /** Arrivée de la ligne des notes. */
    val axis = Animatable(0f)
    private var running: Job? = null

    fun play() {
        if (phase != RevealPhase.WAITING) return
        // Vue dès qu'elle commence : la quitter au milieu ne la rejouera pas.
        onSeen()
        phase = RevealPhase.RUNNING
        if (!BeefMotion.isAllowed()) return finish(BeefMotion.close())
        running = scope.launch {
            letScreenSettle()
            launch { axis.animateTo(1f, BeefMotion.surface()) }
            delay(FIRST_CARD_MILLIS)
            turns.forEachIndexed { index, turn ->
                if (index > 0) delay(BETWEEN_CARDS_MILLIS)
                if (index > 0 && index == turns.lastIndex) delay(BEFORE_LAST_MILLIS)
                haptics.tick()
                scope.launch { turn.animateTo(1f, BeefMotion.moment()) }
            }
            delay(BEFORE_AVERAGE_MILLIS)
            finish(BeefMotion.moment())
        }
    }

    fun skip() {
        if (phase != RevealPhase.RUNNING) return
        running?.cancel()
        finish(BeefMotion.close())
    }

    private fun finish(spec: AnimationSpec<Float>) {
        phase = RevealPhase.DONE
        haptics.confirm()
        scope.launch {
            letScreenSettle()
            turns.forEach { launch { it.animateTo(1f, spec) } }
            launch { average.animateTo(1f, spec) }
            launch { axis.animateTo(1f, spec) }
        }
    }

    /** Changer de phase redessine l'écran. Partir avant la fin ferait attendre chaque image derrière la précédente. */
    private suspend fun letScreenSettle() = repeat(FRAMES_TO_SETTLE) { withFrameNanos { } }
}

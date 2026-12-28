package mg.beef.app.feature.meal.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mg.beef.app.core.ui.BeefMotion

private const val FIRST_CARD_MILLIS = 220L
private const val BETWEEN_CARDS_MILLIS = 540L

/** Le silence avant la moyenne est le plus long. */
private const val BEFORE_AVERAGE_MILLIS = 660L

enum class RevealPhase { WAITING, RUNNING, DONE }

/**
 * Les cartes se retournent l'une après l'autre, puis la moyenne arrive. Un toucher montre tout.
 * [areKnown] dit, pour chaque carte, si la personne connaît déjà sa note : elle est alors visible dès le début.
 */
@Stable
class RevealTimeline(
    private val scope: CoroutineScope,
    private val haptics: HapticFeedback,
    areKnown: List<Boolean>,
    private val onSeen: () -> Unit
) {
    var phase by mutableStateOf(RevealPhase.WAITING)
        private set

    /** De 0, carte cachée, à 1, note visible. */
    val turns = areKnown.map { Animatable(if (it) 1f else 0f) }
    private val hiddenTurns = turns.filterIndexed { index, _ -> !areKnown[index] }
    val average = Animatable(0f)
    val dimming = Animatable(0f)
    private var running: Job? = null

    fun play() {
        if (phase != RevealPhase.WAITING) return
        // Vue dès qu'elle commence : la quitter au milieu ne la rejouera pas.
        onSeen()
        phase = RevealPhase.RUNNING
        if (!BeefMotion.isAllowed()) return finish(BeefMotion.close())
        running = scope.launch {
            launch { dimming.animateTo(1f, BeefMotion.surface()) }
            delay(FIRST_CARD_MILLIS)
            hiddenTurns.forEachIndexed { index, turn ->
                if (index > 0) delay(BETWEEN_CARDS_MILLIS)
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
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
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        hiddenTurns.forEach { scope.launch { it.animateTo(1f, spec) } }
        scope.launch { average.animateTo(1f, spec) }
        scope.launch { dimming.animateTo(0f, BeefMotion.surface()) }
    }
}

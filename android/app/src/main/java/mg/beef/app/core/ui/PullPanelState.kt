package mg.beef.app.core.ui

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.snap
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** Part de la hauteur que le panneau laisse libre quand il est à moitié ouvert. */
private const val HALF_TOP = 0.42f
private const val AT_STOP_PIXELS = 0.5f

/** Au-delà, en dp par seconde, un geste est une pichenette : son sens compte plus que l'endroit où il s'arrête. */
private const val FLICK_SPEED = 450

enum class PanelStop { SUMMARY, HALF, FULL }

/** Place prise par chaque partie du panneau, en pixels. */
internal data class PanelSizes(val area: Int = 0, val header: Int = 0, val footer: Int = 0, val row: Int = 0)

/** Où en est le panneau. Son décalage change à chaque image : le lire au dessin seulement. */
@Stable
class PullPanelState(initial: PanelStop = PanelStop.SUMMARY) {
    internal val drag = AnchoredDraggableState(initial)
    internal val give = PanelGive()
    private var sizes by mutableStateOf(PanelSizes())
    private var moveCount = 0

    /** Dernier arrêt atteint : il ne change pas tant que le doigt ou le ressort bouge. */
    val stop: PanelStop get() = drag.settledValue

    /** Faux tant que le panneau n'a pas été posé : il ne sait pas encore où s'arrêter. */
    val isReady: Boolean get() = sizes.area > 0 && sizes.header > 0

    /** Hauteur du résumé, seul visible quand le panneau est replié, en pixels. */
    val summaryHeight: Int get() = sizes.header

    /** Hauteur où le panneau peut monter, en pixels. */
    val areaHeight: Int get() = sizes.area

    /** Ce que le panneau couvre, en pixels. Change à chaque image : à lire au dessin seulement. */
    val visibleHeight: Float get() = if (!isReady) 0f else sizes.area - shownOffset

    /** Place libre au-dessus du panneau à moitié ouvert ; nulle s'il ne s'y arrête pas. */
    val halfOffset: Float?
        get() = drag.anchors.takeIf { it.hasPositionFor(PanelStop.HALF) }?.positionOf(PanelStop.HALF)
    internal val isMoving: Boolean get() = moveCount > 0
    internal val shownOffset: Float get() = offset + give.offset
    internal val offset: Float get() = drag.offset.takeUnless { it.isNaN() } ?: 0f

    /** De 0, pied entier, à 1, pied sorti par le bas quand il ne reste que le résumé. */
    internal val footerHiding: Float
        get() {
            val anchors = drag.anchors
            if (anchors.size == 0) return 1f
            val end = anchors.positionOf(PanelStop.SUMMARY)
            val start = if (anchors.hasPositionFor(PanelStop.HALF)) anchors.positionOf(PanelStop.HALF) else 0f
            return if (end <= start) 0f else ((offset - start) / (end - start)).coerceIn(0f, 1f)
        }

    /** Va à [stop], ou s'ouvre en entier quand la hauteur manque pour s'arrêter à moitié. */
    suspend fun goTo(stop: PanelStop) {
        if (!isReady) return
        val target = if (drag.anchors.hasPositionFor(stop)) stop else PanelStop.FULL
        moveTo(target, velocity = 0f)
    }

    /** Arrêt voisin : plus ouvert si [step] vaut 1, plus replié s'il vaut -1. */
    internal fun next(step: Int): PanelStop {
        val stops = PanelStop.entries.filter { drag.anchors.hasPositionFor(it) }
        return stops.getOrElse(stops.indexOf(stop) + step) { stop }
    }

    internal fun fit(change: (PanelSizes) -> PanelSizes) {
        val fitted = change(sizes)
        if (fitted == sizes) return
        if (fitted.area > 0 && fitted.header > 0) {
            val anchors = anchorsOf(fitted)
            val target = drag.targetValue
            drag.updateAnchors(anchors, if (anchors.hasPositionFor(target)) target else PanelStop.FULL)
        }
        // En dernier : qui attend [isReady] doit trouver des arrêts déjà posés.
        sizes = fitted
    }

    /** Une commande arrêtée par une autre se termine après le début de la suivante : on les compte. */
    internal suspend fun <T> move(block: suspend () -> T): T {
        moveCount++
        return try {
            block()
        } finally {
            moveCount--
        }
    }

    /** Un doigt se pose : le ressort en cours s'arrête là où il est. */
    internal suspend fun hold() {
        if (isMoving) drag.anchoredDrag(MutatePriority.UserInput) { }
    }

    /** Rejoint l'arrêt voulu par le geste. Déjà à un arrêt, il ne fait que le retenir. */
    internal suspend fun settle(velocity: Float, density: Density) {
        val target = targetOf(velocity, density) ?: return
        if (target != stop || !isAtStop()) moveTo(target, velocity)
    }

    internal fun isAtStop(): Boolean {
        val closest = drag.anchors.closestAnchor(offset) ?: return true
        return abs(drag.anchors.positionOf(closest) - offset) < AT_STOP_PIXELS
    }

    internal fun targetOf(velocity: Float, density: Density): PanelStop? {
        val isFlick = abs(velocity) > with(density) { FLICK_SPEED.dp.toPx() }
        val next = if (isFlick && !isAtStop()) drag.anchors.closestAnchor(offset, velocity > 0) else null
        return next ?: drag.anchors.closestAnchor(offset)
    }

    private suspend fun moveTo(target: PanelStop, velocity: Float) = move {
        drag.anchoredDrag(target) { anchors, latest ->
            val end = anchors.positionOf(latest)
            animate(offset, end, velocity, panelMotion()) { value, speed -> dragTo(value, speed) }
        }
    }

    companion object {
        val Saver: Saver<PullPanelState, String> =
            Saver(save = { it.stop.name }, restore = { PullPanelState(PanelStop.valueOf(it)) })
    }
}

@Composable
fun rememberPullPanelState(): PullPanelState = rememberSaveable(saver = PullPanelState.Saver) { PullPanelState() }

internal fun panelMotion(): AnimationSpec<Float> = if (BeefMotion.isAllowed()) BeefMotion.surface() else snap()

private fun anchorsOf(sizes: PanelSizes): DraggableAnchors<PanelStop> {
    val summary = (sizes.area - sizes.header).coerceAtLeast(0).toFloat()
    val half = sizes.area * HALF_TOP
    return DraggableAnchors {
        PanelStop.FULL at 0f
        // À moitié, il faut voir au moins un lieu au-dessus du pied.
        if (half + sizes.footer + sizes.row <= summary) PanelStop.HALF at half
        PanelStop.SUMMARY at summary
    }
}

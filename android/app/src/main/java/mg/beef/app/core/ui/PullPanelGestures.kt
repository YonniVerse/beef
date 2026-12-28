package mg.beef.app.core.ui

import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Glisser la poignée, le résumé ou le pied déplace le panneau. */
@Composable
internal fun Modifier.pullsPanel(state: PullPanelState): Modifier {
    val density = LocalDensity.current
    val fling = remember(state, density) { PanelFling(state, density) }
    // Démarrer dès l'appui volerait son clic à un bouton touché en plein mouvement : [catchesPanel] arrête le ressort.
    return anchoredDraggable(
        state = state.drag,
        orientation = Orientation.Vertical,
        overscrollEffect = state.give,
        startDragImmediately = false,
        flingBehavior = fling
    )
}

@Composable
internal fun rememberListPull(state: PullPanelState): NestedScrollConnection {
    val density = LocalDensity.current
    return remember(state, density) { ListPull(state, density) }
}

/** Un appui arrête le panneau en mouvement. Relevé sans avoir glissé ni touché un bouton, il le laisse finir. */
internal fun Modifier.catchesPanel(state: PullPanelState, scope: CoroutineScope): Modifier =
    pointerInput(state, scope) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val caught = scope.launch { state.hold() }
            do {
                val event = awaitPointerEvent(PointerEventPass.Final)
            } while (event.changes.any { it.pressed })
            scope.launch {
                caught.join()
                // Le geste ou le bouton lance son propre mouvement avant l'image suivante.
                withFrameNanos { }
                if (!state.isMoving) state.settle(velocity = 0f, density = this@pointerInput)
            }
        }
    }

private class PanelFling(private val state: PullPanelState, private val density: Density) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float = state.move {
        val target = state.targetOf(initialVelocity, density) ?: return@move initialVelocity
        val end = state.drag.anchors.positionOf(target)
        animate(state.offset, end, initialVelocity, panelMotion()) { value, _ -> scrollBy(value - state.offset) }
        0f
    }
}

/** Sous un même doigt, le panneau s'ouvre avant que la liste défile, et la liste remonte avant qu'il descende. */
private class ListPull(private val state: PullPanelState, private val density: Density) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0 && source == NestedScrollSource.UserInput) pull(available) else Offset.Zero

    /** L'élan de la liste s'arrête en haut : seul un doigt fait descendre le panneau. */
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0 && source == NestedScrollSource.UserInput) pull(available) else Offset.Zero

    override suspend fun onPreFling(available: Velocity): Velocity {
        val isBetweenStops = !state.isAtStop()
        state.settle(available.y, density)
        return if (isBetweenStops) available else Velocity.Zero
    }

    private fun pull(available: Offset) = Offset(0f, state.drag.dispatchRawDelta(available.y))
}

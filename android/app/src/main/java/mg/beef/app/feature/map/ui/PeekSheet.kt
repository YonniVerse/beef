package mg.beef.app.feature.map.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PanelShape
import mg.beef.app.core.ui.panelMotion

private val PullDistance = 44.dp
private val FlickSpeed = 450.dp

/** Il n'y a pas de cran plus haut : la fiche résiste au doigt qui monte. */
private const val UPWARD_SHARE = 0.25f

private enum class PeekPull { CLOSE, OPEN, STAY }

/**
 * Fiche basse du lieu touché, posée sur le bas du plan. Le bouton retour ou le doigt vers le bas la ferme. Le doigt
 * vers le haut ouvre le lieu.
 */
@Composable
fun PlacePeek(
    peeked: PeekedPlace?,
    actions: PeekActions,
    modifier: Modifier = Modifier,
    state: PeekState = remember { PeekState() }
) {
    // Fermée, la fiche garde son contenu le temps de sortir de l'écran.
    var shown by remember { mutableStateOf(peeked) }
    if (peeked != null) shown = peeked
    val scope = rememberCoroutineScope()
    val motion = remember(scope, state) { PeekMotion(state, scope) }
    val isOpen = peeked != null
    LaunchedEffect(isOpen) {
        if (isOpen) state.hidden.animateTo(0f, panelMotion()) else state.hidden.animateTo(1f, closeMotion())
        if (!isOpen) shown = null
    }
    BackHandler(isOpen, actions.onClose)
    val density = LocalDensity.current
    shown?.let { place ->
        val surface = modifier
            .onSizeChanged { state.height = it.height }
            .graphicsLayer { translationY = size.height * state.hidden.value }
            .draggable(
                state = motion.drag,
                orientation = Orientation.Vertical,
                enabled = isOpen,
                onDragStarted = { motion.pulled = 0f },
                onDragStopped = { velocity ->
                    when (motion.release(velocity, density)) {
                        PeekPull.CLOSE -> actions.onClose()
                        PeekPull.OPEN -> actions.onOpen(place.place, null)
                        PeekPull.STAY -> Unit
                    }
                }
            )
            .shadow(16.dp, PanelShape)
            .background(ColorPair.BODY.background)
        PeekContent(place, actions, surface)
    }
}

private fun closeMotion(): AnimationSpec<Float> = if (BeefMotion.isAllowed()) BeefMotion.close() else snap()

private class PeekMotion(state: PeekState, private val scope: CoroutineScope) {
    private val hidden = state.hidden
    private val height by derivedStateOf { state.height.coerceAtLeast(1) }

    /** Chemin du doigt depuis le début du geste, sans la résistance. */
    var pulled = 0f

    val drag = DraggableState { delta ->
        pulled += delta
        val followed = if (hidden.value + delta / height < 0f) delta * UPWARD_SHARE else delta
        // Sans attendre la prochaine image : la fiche reste sous le doigt.
        scope.launch(start = CoroutineStart.UNDISPATCHED) { hidden.snapTo(hidden.value + followed / height) }
    }

    /** Le ressort repart à la vitesse du doigt. Fermer n'est décidé qu'ici : l'appelant retire ensuite le lieu. */
    fun release(velocity: Float, density: Density): PeekPull {
        val pull = with(density) { pullOf(velocity, FlickSpeed.toPx(), PullDistance.toPx()) }
        scope.launch {
            if (pull == PeekPull.CLOSE) {
                hidden.animateTo(1f, closeMotion(), velocity / height)
            } else {
                hidden.animateTo(0f, panelMotion())
            }
        }
        return pull
    }

    /** Une pichenette en sens inverse annule, même après un long chemin. */
    private fun pullOf(velocity: Float, flick: Float, distance: Float): PeekPull = when {
        velocity > flick -> if (pulled > 0) PeekPull.CLOSE else PeekPull.STAY
        velocity < -flick -> if (pulled < 0) PeekPull.OPEN else PeekPull.STAY
        pulled > distance -> PeekPull.CLOSE
        pulled < -distance -> PeekPull.OPEN
        else -> PeekPull.STAY
    }
}

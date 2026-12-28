package mg.beef.app.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role

private const val PRESSED_SCALE = 0.97f

/** Appui qui se voit : la surface rétrécit à peine sous le doigt. À placer avant le fond et la forme. */
@Composable
fun Modifier.pressable(
    onClick: () -> Unit,
    isEnabled: Boolean = true,
    interactions: MutableInteractionSource = remember { MutableInteractionSource() },
    pressedScale: Float = PRESSED_SCALE
): Modifier {
    // Bâti à part : parti d'ici, il reprendrait les marges et la taille déjà reçues, qui compteraient deux fois.
    val clickable = Modifier.clickable(
        interactionSource = interactions,
        indication = null,
        enabled = isEnabled,
        role = Role.Button,
        onClick = onClick
    )
    if (!BeefMotion.isAllowed()) return then(clickable)
    val isPressed by interactions.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = if (isPressed) BeefMotion.press() else BeefMotion.release()
    )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }.then(clickable)
}

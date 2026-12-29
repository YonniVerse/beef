package mg.beef.app.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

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
    return pressableScale(interactions, pressedScale).then(clickable)
}

/** Réduit toute la surface, y compris son fond, pendant l'appui. */
@Composable
fun Modifier.pressableScale(interactions: MutableInteractionSource, pressedScale: Float = PRESSED_SCALE): Modifier {
    if (!BeefMotion.isAllowed()) return this
    val isPressed by interactions.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = if (isPressed) BeefMotion.press() else BeefMotion.release()
    )
    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** Rend le focus clavier visible comme sur les boutons principaux. */
@Composable
fun Modifier.focusRing(
    interactions: MutableInteractionSource,
    color: Color,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp)
): Modifier {
    val isFocused by interactions.collectIsFocusedAsState()
    return then(if (isFocused) Modifier.padding(4.dp).border(3.dp, color, shape) else Modifier)
}

package mg.beef.app.core.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
private const val PRESS_MILLIS = 140
private val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/** Appui qui se voit : la surface rétrécit à peine sous le doigt. À placer avant le fond et la forme. */
@Composable
fun Modifier.pressable(
    onClick: () -> Unit,
    isEnabled: Boolean = true,
    interactions: MutableInteractionSource = remember { MutableInteractionSource() }
): Modifier {
    val isPressed by interactions.collectIsPressedAsState()
    val scale = animateFloatAsState(if (isPressed) PRESSED_SCALE else 1f, tween(PRESS_MILLIS, easing = EaseOut))
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }.clickable(interactions, indication = null, enabled = isEnabled, role = Role.Button, onClick = onClick)
}

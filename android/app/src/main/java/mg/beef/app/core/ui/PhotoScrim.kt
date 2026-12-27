package mg.beef.app.core.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Part de la teinte à la hauteur de la première ligne de texte. En dessous, elle ne fait qu'augmenter. */
const val SCRIM_ALPHA_AT_TEXT = 0.86f

private val FadeAboveText = 150.dp
private val FadeBelowTextTop = 90.dp

/**
 * Assombrit la photo derrière un bloc de texte. Le dégradé est attaché au texte, pas à la photo : son contraste reste
 * le même quand la photo défile moins vite ou que le texte grandit.
 */
fun Modifier.photoScrim(tint: Color): Modifier = drawWithCache {
    val fade = FadeAboveText.toPx()
    val settle = FadeBelowTextTop.toPx()
    val brush = Brush.verticalGradient(
        0f to tint.copy(alpha = 0f),
        fade / (fade + settle) to tint.copy(alpha = SCRIM_ALPHA_AT_TEXT),
        1f to tint,
        startY = -fade,
        endY = settle
    )
    onDrawBehind { drawRect(brush, Offset(0f, -fade), Size(size.width, size.height + fade)) }
}

package mg.beef.app.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R

private const val HIDDEN_SCALE = 0.7f

/** Rond plein quand c'est choisi, vide sinon. La ligne entière porte l'état pour TalkBack. */
@Composable
fun CheckMark(isChecked: Boolean, modifier: Modifier = Modifier) {
    val shown = animateFloatAsState(if (isChecked) 1f else 0f, BeefMotion.release())
    Box(modifier.size(28.dp).border(2.dp, ColorPair.SECONDARY.foreground, CircleShape)) {
        Box(
            Modifier
                .size(28.dp)
                .graphicsLayer {
                    alpha = shown.value.coerceIn(0f, 1f)
                    scaleX = HIDDEN_SCALE + (1f - HIDDEN_SCALE) * shown.value
                    scaleY = scaleX
                }
                .background(ColorPair.SELECTED.background, CircleShape)
        ) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = ColorPair.SELECTED.foreground)
        }
    }
}

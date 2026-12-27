package mg.beef.app.core.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Le nombre est toujours écrit à côté : cette barre n'ajoute rien pour TalkBack. */
@Composable
fun ProgressBar(fraction: Float, color: Color, track: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier.fillMaxWidth().height(8.dp).drawBehind {
            val radius = CornerRadius(size.height / 2)
            drawRoundRect(track, cornerRadius = radius)
            if (fraction > 0f) {
                val width = (size.width * fraction).coerceAtLeast(size.height)
                drawRoundRect(color, size = Size(width, size.height), cornerRadius = radius)
            }
        }
    )
}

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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

/** Le nombre est toujours écrit à côté : cette barre n'ajoute rien pour TalkBack. */
@Composable
fun ProgressBar(
    fraction: Float,
    color: Color,
    track: Color,
    modifier: Modifier = Modifier,
    gained: GainedPart? = null
) {
    Spacer(
        modifier.fillMaxWidth().height(8.dp).drawBehind {
            drawBar(size.width, track)
            if (fraction <= 0f) return@drawBehind
            val filled = (size.width * fraction).coerceAtLeast(size.height)
            if (gained == null || gained.fraction <= 0f) return@drawBehind drawBar(filled, color)
            drawBar(filled, gained.color)
            // Raccourcie s'il le faut : un seul plat gagné sur cent doit encore se voir.
            val before = minOf(size.width * (fraction - gained.fraction), filled - size.height / 2)
            if (before >= size.height) drawBar(before, color)
        }
    )
}

private fun DrawScope.drawBar(width: Float, color: Color) =
    drawRoundRect(color, size = Size(width, size.height), cornerRadius = CornerRadius(size.height / 2))

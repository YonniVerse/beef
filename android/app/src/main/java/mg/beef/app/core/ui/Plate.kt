package mg.beef.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mg.beef.app.feature.place.ui.tone

private val EmptyRim = 2.dp
private val EmptyDash = 7.dp

/** Une photo servie dans une assiette blanche, ou [name] en initiale sur [tone] s'il n'y en a pas. */
@Composable
fun PhotoPlate(photo: String?, name: String, tone: Color, modifier: Modifier = Modifier, rim: Dp = 5.dp) {
    Box(modifier.shadow(6.dp, CircleShape).background(Color.White, CircleShape).padding(rim)) {
        PhotoOrInitial(
            path = photo,
            name = name,
            tone = tone,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
            size = PhotoSize.MEDIUM
        )
    }
}

@Composable
fun EmptyPlate(modifier: Modifier = Modifier) {
    val color = ColorPair.SECONDARY_FIELD.foreground
    Box(
        modifier.drawBehind {
            val rim = EmptyRim.toPx()
            val dash = EmptyDash.toPx()
            val effect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))
            drawRoundRect(
                color = color,
                topLeft = Offset(rim / 2, rim / 2),
                size = Size(size.width - rim, size.height - rim),
                cornerRadius = CornerRadius(size.width / 2),
                style = Stroke(rim, cap = StrokeCap.Round, pathEffect = effect)
            )
        }
    )
}

package mg.beef.app.feature.place.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import mg.beef.app.core.ui.BeefMotion

private const val FADE_SHARE = 0.2f

/** Pose la page sur sa fiche puis l'agrandit. Tout se lit au dessin : la page n'est ni recomposée ni mesurée. */
fun Modifier.growFrom(opening: PlaceOpening): Modifier = graphicsLayer {
    val progress = opening.progress.coerceIn(0f, 1f)
    if (progress == 1f) return@graphicsLayer
    if (!BeefMotion.isAllowed()) {
        alpha = progress
        return@graphicsLayer
    }
    val origin = opening.origin ?: bottomCard(size)
    val scale = lerp(origin.width / size.width, 1f, progress)
    transformOrigin = TransformOrigin(0f, 0f)
    scaleX = scale
    scaleY = scale
    translationX = lerp(origin.left, 0f, progress)
    translationY = lerp(origin.top, 0f, progress)
    shape = TopWindow(
        height = lerp(origin.height, size.height, progress) / scale,
        radius = lerp(CardRadius.toPx(), 0f, progress) / scale
    )
    clip = true
    alpha = (progress / FADE_SHARE).coerceAtMost(1f)
}

/** Haut de la page, arrondi : le reste apparaît à mesure que la hauteur grandit. */
private data class TopWindow(val height: Float, val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Rounded(RoundRect(0f, 0f, size.width, height, CornerRadius(radius)))
}

private fun bottomCard(page: Size) =
    Rect(left = page.width * 0.05f, top = page.height * 0.6f, right = page.width * 0.95f, bottom = page.height * 0.86f)

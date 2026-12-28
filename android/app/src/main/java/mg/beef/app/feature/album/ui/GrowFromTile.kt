package mg.beef.app.feature.album.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import mg.beef.app.core.ui.BeefMotion

/** Tirée d'un tiers d'écran, la photo laisse voir l'album. */
private const val VEIL_DRAG_SHARE = 0.35f
private const val VEIL_FADE = 0.6f
private const val CONTROLS_DRAG_SHARE = 0.12f
private const val DRAG_SHRINK = 0.35f

/** Part de l'écran déjà parcourue par le doigt, sur [share] de la hauteur. */
private fun PhotoOpening.dragShare(height: Float, share: Float) = (dragged / (height * share)).coerceIn(0f, 1f)

fun PhotoOpening.veilAlpha(height: Float): Float =
    progress.coerceIn(0f, 1f) * (1f - dragShare(height, VEIL_DRAG_SHARE) * VEIL_FADE)

fun PhotoOpening.controlsAlpha(height: Float): Float =
    progress.coerceIn(0f, 1f) * (1f - dragShare(height, CONTROLS_DRAG_SHARE))

/** Pose la photo sur sa vignette, recadrée comme elle, puis la découvre. Tout se lit au dessin. */
fun Modifier.growFromTile(opening: PhotoOpening, photoId: String, ratio: Float): Modifier = graphicsLayer {
    val progress = opening.progress.coerceIn(0f, 1f)
    val tile = opening.tiles[photoId]
    if (!BeefMotion.isAllowed() || tile == null || tile.isEmpty) {
        alpha = progress
        translationY = opening.dragged
        return@graphicsLayer
    }
    val shrink = 1f - DRAG_SHRINK * (opening.dragged / size.height).coerceIn(0f, 1f)
    if (progress == 1f) {
        scaleX = shrink
        scaleY = shrink
        translationY = opening.dragged
        return@graphicsLayer
    }
    settleOn(tile, fittedSize(size, ratio), progress, shrink)
    translationY += opening.dragged * progress
}

private fun GraphicsLayerScope.settleOn(tile: Rect, photo: Size, progress: Float, fullScale: Float) {
    val covering = maxOf(tile.width / photo.width, tile.height / photo.height)
    val scale = lerp(covering, fullScale, progress)
    scaleX = scale
    scaleY = scale
    translationX = lerp(tile.center.x - size.center.x, 0f, progress)
    translationY = lerp(tile.center.y - size.center.y, 0f, progress)
    clip = true
    shape = CenteredWindow(
        Size(lerp(tile.width / covering, photo.width, progress), lerp(tile.height / covering, photo.height, progress))
    )
}

/** Taille de la photo entière dans l'écran. */
private fun fittedSize(screen: Size, ratio: Float): Size = if (screen.width / screen.height > ratio) {
    Size(screen.height * ratio, screen.height)
} else {
    Size(screen.width, screen.width / ratio)
}

private data class CenteredWindow(val window: Size) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val left = (size.width - window.width) / 2
        val top = (size.height - window.height) / 2
        return Outline.Rounded(RoundRect(left, top, left + window.width, top + window.height, CornerRadius.Zero))
    }
}

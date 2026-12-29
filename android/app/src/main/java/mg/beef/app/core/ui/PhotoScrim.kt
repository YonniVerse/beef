package mg.beef.app.core.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Part de la teinte à la hauteur de la première ligne de texte. En dessous, elle ne fait qu'augmenter. */
const val SCRIM_ALPHA_AT_TEXT = 0.86f
const val ALBUM_SCRIM_ALPHA_AT_TEXT = 0.60f
const val ALBUM_SCRIM_BOTTOM_ALPHA = 0.70f

private val FadeAboveText = 150.dp
private val FadeBelowTextTop = 90.dp
private val AlbumFade = 72.dp

/**
 * Assombrit la photo derrière un bloc de texte. Le dégradé est attaché au texte, pas à la photo : son contraste reste
 * le même quand la photo défile moins vite ou que le texte grandit.
 */
fun Modifier.photoScrim(tint: Color): Modifier = scrim(tint, FadeAboveText, FadeBelowTextTop, SCRIM_ALPHA_AT_TEXT, 1f)

/** Voile de l'album : plus court et plus léger, pour laisser voir la photo. */
fun Modifier.albumPhotoScrim(tint: Color): Modifier =
    scrim(tint, AlbumFade, AlbumFade, ALBUM_SCRIM_ALPHA_AT_TEXT, ALBUM_SCRIM_BOTTOM_ALPHA)

private fun Modifier.scrim(tint: Color, above: Dp, below: Dp, alphaAtText: Float, bottomAlpha: Float) = drawWithCache {
    val fade = above.toPx()
    val settle = below.toPx()
    val brush = Brush.verticalGradient(
        0f to tint.copy(alpha = 0f),
        fade / (fade + settle) to tint.copy(alpha = alphaAtText),
        1f to tint.copy(alpha = bottomAlpha),
        startY = -fade,
        endY = settle
    )
    onDrawBehind { drawRect(brush, Offset(0f, -fade), Size(size.width, size.height + fade)) }
}

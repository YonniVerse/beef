package mg.beef.app.feature.signin.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.ceil
import kotlin.math.roundToInt
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.HomeVeil

private val WallColumns = listOf(
    listOf(R.drawable.mur_pizza1, R.drawable.mur_brochettes1, R.drawable.mur_samosas, R.drawable.mur_burger1),
    listOf(R.drawable.mur_langoustes, R.drawable.mur_pizza2, R.drawable.mur_pates, R.drawable.mur_brochettes3),
    listOf(R.drawable.mur_burger2, R.drawable.mur_curry, R.drawable.mur_pizza3, R.drawable.mur_brochettes2)
)

private val BaseColumnWidth = 132.dp
private val TileGap = 8.dp
private val TotalBleed = 52.dp
private val ColumnShift = 70.dp
private val DriftPerSecond = 9.dp
private val TileShape = RoundedCornerShape(22.dp)
private const val TILE_ASPECT_HEIGHT = 4f / 3f
private const val MIDDLE_SPEED_SHARE = 0.8f
private const val MIN_COLUMNS = 3
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val MAX_FRAME_SECONDS = 0.064f
private const val VEIL_MID_STOP = 0.5f
private const val VEIL_TOP_STOP = 0.3f
private const val VEIL_BOTTOM_STOP = 0.78f

/** Mur de photos en défilement continu, arrêté hors écran ou en mouvement réduit. */
@Composable
fun PhotoWall(isVisible: Boolean, modifier: Modifier = Modifier) {
    val elapsed = rememberDriftSeconds(isVisible)
    BoxWithConstraints(modifier.fillMaxSize().background(HomeVeil.backdrop).clearAndSetSemantics { }) {
        val stepWidth = BaseColumnWidth + TileGap
        val columnCount = ((maxWidth + TotalBleed) / stepWidth).roundToInt().coerceAtLeast(MIN_COLUMNS)
        val columnWidth = maxOf(BaseColumnWidth, (maxWidth + TotalBleed - TileGap * (columnCount - 1)) / columnCount)
        val tileHeight = columnWidth * TILE_ASPECT_HEIGHT
        val startX = (maxWidth - (columnWidth * columnCount + TileGap * (columnCount - 1))) / 2
        val spanDp = (tileHeight + TileGap) * WallColumns.first().size
        val repeatCount = (ceil(maxHeight / spanDp).toInt() + 1).coerceAtLeast(2)
        for (index in 0 until columnCount) {
            WallColumn(
                photos = WallColumns[index % WallColumns.size],
                repeatCount = repeatCount,
                index = index,
                columnWidth = columnWidth,
                tileHeight = tileHeight,
                xOffset = startX + (columnWidth + TileGap) * index,
                elapsed = elapsed
            )
        }
        HomeVeilOverlay()
    }
}

@Composable
private fun rememberDriftSeconds(isVisible: Boolean): State<Float> {
    val lifecycleOwner = LocalLifecycleOwner.current
    val elapsed = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isVisible, lifecycleOwner) {
        if (!isVisible) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (!BeefMotion.isAllowed()) return@repeatOnLifecycle
            var lastNanos = 0L
            while (true) {
                // Moins d'un pixel par image : une image sur deux suffit et ménage la batterie.
                withFrameNanos { }
                withFrameNanos { nanos ->
                    if (lastNanos != 0L) {
                        elapsed.floatValue += ((nanos - lastNanos) / NANOS_PER_SECOND).coerceAtMost(MAX_FRAME_SECONDS)
                    }
                    lastNanos = nanos
                }
            }
        }
    }
    return elapsed
}

@Composable
private fun WallColumn(
    photos: List<Int>,
    repeatCount: Int,
    index: Int,
    columnWidth: Dp,
    tileHeight: Dp,
    xOffset: Dp,
    elapsed: State<Float>
) {
    val density = LocalDensity.current
    val spanPx = with(density) { ((tileHeight + TileGap) * photos.size).toPx() }
    val driftPx = with(density) { DriftPerSecond.toPx() }
    val phasePx = with(density) { (ColumnShift * index).toPx() }
    val isDownward = index % 2 == 1
    val speed = if (isDownward) MIDDLE_SPEED_SHARE else 1f
    Column(
        verticalArrangement = Arrangement.spacedBy(TileGap),
        modifier = Modifier
            .offset(x = xOffset)
            .width(columnWidth)
            // Une colonne dépasse toujours l'écran : bornée à sa hauteur, elle perdrait ses dernières photos.
            .wrapContentHeight(Alignment.Top, unbounded = true)
            .graphicsLayer {
                val travelled = (elapsed.value * driftPx * speed + phasePx) % spanPx
                translationY = if (isDownward) travelled - spanPx else -travelled
            }
    ) {
        repeat(repeatCount) {
            photos.forEach { photoRes ->
                Image(
                    painter = painterResource(photoRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(tileHeight).clip(TileShape)
                )
            }
        }
    }
}

@Composable
private fun HomeVeilOverlay() {
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0f to HomeVeil.scrim.copy(alpha = HomeVeil.TOP_ALPHA),
                VEIL_TOP_STOP to HomeVeil.scrim.copy(alpha = HomeVeil.TOP_ALPHA),
                VEIL_MID_STOP to HomeVeil.scrim.copy(alpha = HomeVeil.MID_ALPHA),
                VEIL_BOTTOM_STOP to HomeVeil.scrim.copy(alpha = HomeVeil.BOTTOM_ALPHA),
                1f to HomeVeil.scrim.copy(alpha = HomeVeil.BOTTOM_ALPHA)
            )
        )
    )
}

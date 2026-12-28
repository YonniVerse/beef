package mg.beef.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

private val ShortHeight = 520.dp
private val WideWidth = 600.dp

/** Au-delà, deux commandes ne tiennent plus sur une ligne, ni un nom un peu long. */
private const val LARGE_FONT_SCALE = 1.3f

@Composable
@ReadOnlyComposable
fun windowSize(): DpSize {
    val size = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { DpSize(size.width.toDp(), size.height.toDp()) }
}

/** Téléphone couché : la hauteur manque, ce qui s'empile debout se range côte à côte. */
@Composable
@ReadOnlyComposable
fun isWideWindow(): Boolean = windowSize().let { it.height < ShortHeight && it.width >= WideWidth }

/** Trop bas pour une fiche entière, même étroit, comme en écran partagé. */
@Composable
@ReadOnlyComposable
fun isShortWindow(): Boolean = windowSize().height < ShortHeight

@Composable
@ReadOnlyComposable
fun isLargeText(): Boolean = LocalDensity.current.fontScale > LARGE_FONT_SCALE

/** En grand texte, un nom prend deux lignes avant d'être coupé. */
@Composable
@ReadOnlyComposable
fun nameLines(): Int = if (isLargeText()) 2 else 1

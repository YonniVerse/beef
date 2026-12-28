package mg.beef.app.feature.map.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PanelStop
import mg.beef.app.core.ui.windowSize

private val MaxColumnWidth = 400.dp

/** Couché, le plan garde un peu plus de la moitié de l'écran. */
private const val COLUMN_SHARE = 0.48f
private const val VEIL_ALPHA = 0.88f

/**
 * Ce qui se pose sur le plan. [sheet] est le panneau, ou la fiche d'un lieu. [tools] reçoit de quoi suivre [sheet] ;
 * [note] un mot en haut du plan.
 */
class MapParts(
    val top: @Composable (Modifier) -> Unit,
    val sheet: @Composable BoxScope.() -> Unit,
    val tools: @Composable (Modifier) -> Unit,
    val note: @Composable (Modifier) -> Unit,
    val dock: @Composable () -> Unit
)

/** Debout, le panneau monte entre la recherche et la barre, qui restent en place. */
@Composable
fun TallMapControls(sheets: MapSheets, isPeeking: Boolean, parts: MapParts, modifier: Modifier = Modifier) {
    var top by remember { mutableIntStateOf(0) }
    var dock by remember { mutableIntStateOf(0) }
    val panel = sheets.panel
    val peek = sheets.peek
    // Un panneau ouvert ne change rien au plan : ses marges attendent qu'il se replie.
    LaunchedEffect(top, dock, panel.stop, panel.summaryHeight, isPeeking, peek.height, sheets.noticeHeight) {
        if (panel.stop != PanelStop.SUMMARY) return@LaunchedEffect
        val sheet = when {
            !panel.isReady -> sheets.noticeHeight
            isPeeking && peek.height > 0 -> peek.height
            else -> panel.summaryHeight
        }
        sheets.cover = MapCover(top = top, bottom = dock + sheet)
    }
    Column(modifier.fillMaxSize()) {
        parts.top(Modifier.onSizeChanged { top = it.height })
        val dockHeight = with(LocalDensity.current) { dock.toDp() }
        Box(Modifier.weight(1f).fillMaxWidth().consumeWindowInsets(PaddingValues(bottom = dockHeight))) {
            parts.note(Modifier.padding(start = 16.dp))
            parts.tools(Modifier.align(Alignment.BottomCenter).followsSheets(sheets))
            parts.sheet(this)
        }
        Box(Modifier.onSizeChanged { dock = it.height }) { parts.dock() }
    }
}

/** Couché, la hauteur manque : la recherche et le panneau tiennent dans une colonne, à gauche du plan. */
@Composable
fun WideMapControls(sheets: MapSheets, parts: MapParts, modifier: Modifier = Modifier) {
    var left by remember { mutableIntStateOf(0) }
    var dock by remember { mutableIntStateOf(0) }
    LaunchedEffect(left, dock) { sheets.cover = MapCover(left = left, bottom = dock) }
    Column(modifier.fillMaxSize()) {
        Row(Modifier.weight(1f)) {
            val start = WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
            val end = WindowInsets.safeDrawing.only(WindowInsetsSides.End)
            val dockHeight = with(LocalDensity.current) { dock.toDp() }
            val column = Modifier
                .onSizeChanged { left = it.width }
                .background(ColorPair.BODY.background)
                // Ce qui est dans la colonne ne doit pas atteindre le plan dessous.
                .pointerInput(Unit) { }
                .windowInsetsPadding(start)
                .consumeWindowInsets(end)
                .consumeWindowInsets(PaddingValues(bottom = dockHeight))
                .width((windowSize().width * COLUMN_SHARE).coerceAtMost(MaxColumnWidth))
                .fillMaxHeight()
            Column(column) {
                parts.top(Modifier)
                Box(Modifier.weight(1f).fillMaxWidth()) { parts.sheet(this) }
            }
            Box(Modifier.weight(1f).fillMaxHeight().windowInsetsPadding(end)) {
                val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
                parts.note(Modifier.windowInsetsPadding(top).padding(start = 16.dp, top = 10.dp))
                parts.tools(Modifier.align(Alignment.BottomCenter))
            }
        }
        Box(Modifier.onSizeChanged { dock = it.height }) { parts.dock() }
    }
}

/** Sans lui, les noms du plan se mêlent à l'heure et à la batterie. */
@Composable
fun StatusBarVeil(modifier: Modifier = Modifier) {
    val color = ColorPair.BODY.background.copy(alpha = VEIL_ALPHA)
    Spacer(modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(color))
}

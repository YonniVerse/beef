package mg.beef.app.feature.map.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import mg.beef.app.feature.place.ui.PlacesUiState

private const val PANEL_HEIGHT_SHARE = 0.72f

/** Carte visible mais fermée : aucun lieu ne se choisit tant que la bande attend un deuxième membre. */
@Composable
fun ClosedMapScreen(uiState: PlacesUiState, modifier: Modifier = Modifier, panel: @Composable () -> Unit) {
    val camera = remember { MapCamera() }
    var panelHeight by remember { mutableIntStateOf(0) }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    LaunchedEffect(camera.map, panelHeight) {
        camera.keepClear(MapCover(bottom = if (isLandscape) 0 else panelHeight))
    }

    Box(modifier.fillMaxSize()) {
        PlaceMap(camera, uiState.copy(selectedId = null), onSelect = {}, Modifier.fillMaxSize())
        StatusBarVeil()
        MapAttribution(
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Start))
                .padding(start = 16.dp)
        )
        MapPanel(
            if (isLandscape) {
                Modifier.align(Alignment.CenterEnd).fillMaxWidth(fraction = 0.5f).fillMaxHeight()
            } else {
                Modifier
                    .align(Alignment.BottomCenter)
                    .heightIn(max = windowHeight * PANEL_HEIGHT_SHARE)
                    .onSizeChanged { panelHeight = it.height }
            },
            content = panel
        )
    }
}

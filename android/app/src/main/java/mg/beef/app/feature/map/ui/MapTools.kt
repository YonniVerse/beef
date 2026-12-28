package mg.beef.app.feature.map.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.pressable

private val PileShape = RoundedCornerShape(24.dp)
private val FadeDistance = 60.dp

/** Le zoom et « Revenir à moi » sous le pouce, la mention du plan en face. */
@Composable
fun MapTools(camera: MapCamera, onReturnToMe: () -> Unit, modifier: Modifier = Modifier, hasZoom: Boolean = true) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)
    ) {
        MapAttribution()
        Column(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(10.dp)) {
            if (hasZoom) ZoomPile(camera)
            RoundButton(R.drawable.ic_locate, stringResource(R.string.locate_action), onReturnToMe)
        }
    }
}

@Composable
private fun ZoomPile(camera: MapCamera) {
    Column(Modifier.shadow(6.dp, PileShape).background(ColorPair.BODY.background).width(48.dp)) {
        ZoomButton(R.drawable.ic_add, stringResource(R.string.map_zoom_in)) { camera.zoomBy(1.0) }
        HorizontalDivider(color = ColorPair.PROGRESS.background)
        ZoomButton(R.drawable.ic_remove, stringResource(R.string.map_zoom_out)) { camera.zoomBy(-1.0) }
    }
}

@Composable
private fun ZoomButton(@DrawableRes icon: Int, description: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).pressable(onClick), Alignment.Center) {
        Icon(painterResource(icon), description, tint = ColorPair.BODY.foreground)
    }
}

/** Pose ces boutons juste au-dessus du panneau ou de la fiche, et les efface quand la place manque. */
fun Modifier.followsSheets(sheets: MapSheets): Modifier = graphicsLayer {
    val panel = sheets.panel
    if (!panel.isReady) {
        translationY = -sheets.noticeHeight.toFloat()
        return@graphicsLayer
    }
    val covered = maxOf(panel.visibleHeight, sheets.peek.visibleHeight)
    val fade = FadeDistance.toPx()
    val restingRoom = (panel.areaHeight - panel.summaryHeight).toFloat()
    // À moitié ouvert, un panneau trop haut les pousserait sous la recherche.
    val goneAt = panel.halfOffset?.takeIf { it < size.height } ?: (minOf(size.height, restingRoom) - fade)
    translationY = -covered
    alpha = ((panel.areaHeight - covered - goneAt) / fade).coerceIn(0f, 1f)
    // Invisibles, ils ne doivent plus prendre d'appui.
    if (alpha == 0f) translationX = size.width * 2
}

/** Un mot posé en haut du plan, sans rien déplacer. */
@Composable
fun MapNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = ColorPair.BODY.foreground,
        style = BeefText.small,
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(16.dp))
            .background(ColorPair.BODY.background)
            .heightIn(min = 32.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
    )
}

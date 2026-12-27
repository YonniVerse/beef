package mg.beef.app.feature.map.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair

private const val COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"
private val PanelShape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp)

/** Panneau blanc posé sur le bas du plan. */
@Composable
fun MapPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .shadow(16.dp, PanelShape)
            .background(ColorPair.BODY.background)
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) { content() }
}

/** Mention obligatoire des données OpenStreetMap. */
@Composable
fun MapAttribution(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Box(
        contentAlignment = Alignment.BottomStart,
        modifier = modifier
            .clickable(onClickLabel = stringResource(R.string.map_attribution_action)) {
                uriHandler.openUri(COPYRIGHT_URL)
            }
            .heightIn(min = 48.dp)
    ) {
        Text(
            text = stringResource(R.string.map_attribution),
            color = ColorPair.SECONDARY.foreground,
            style = BeefText.attribution,
            modifier = Modifier
                .background(ColorPair.SECONDARY.background, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

package mg.beef.app.feature.profile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefPalette
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.pressableScale
import mg.beef.app.core.ui.theme.ColorTheme

private val PreviewCorner = 20.dp
private val PreviewInset = 12.dp
private val PreviewHeight = 104.dp
private val RingWidth = 3.dp

/** Part de la hauteur du plan où la rue entre à gauche, puis sort à droite. */
private const val ROAD_ENTRY = 0.8f
private const val ROAD_EXIT = 0.2f
private const val BUTTON_START = 0.4f

@Composable
fun ColorChoices(chosen: ColorTheme, onChoose: (ColorTheme) -> Unit, modifier: Modifier = Modifier) {
    val isDark = isSystemInDarkTheme()
    val group = stringResource(R.string.colors_title)
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.selectableGroup().semantics { contentDescription = group }
    ) {
        ColorTheme.entries.forEach { theme ->
            ColorChoice(theme, isDark, theme == chosen, onSelect = { onChoose(theme) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ColorChoice(
    theme: ColorTheme,
    isDark: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier
) {
    val interactions = remember { MutableInteractionSource() }
    val text = if (isSelected) ColorPair.BODY else ColorPair.SECONDARY
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .pressableScale(interactions)
            .selectable(isSelected, interactions, indication = null, role = Role.RadioButton, onClick = onSelect)
    ) {
        val ring = if (isSelected) ColorPair.BODY.foreground else Color.Transparent
        ColorPreview(
            theme.palette(isDark),
            Modifier.border(RingWidth, ring, RoundedCornerShape(PreviewCorner + RingWidth * 2)).padding(RingWidth * 2)
        )
        Text(theme.label, color = text.foreground, style = BeefText.label)
    }
}

/** L'accueil en tout petit : le plan et un lieu goûté, puis la barre et son bouton. Le nom est écrit à côté. */
@Composable
private fun ColorPreview(palette: BeefPalette, modifier: Modifier) {
    Canvas(modifier.fillMaxWidth().height(PreviewHeight).clip(RoundedCornerShape(PreviewCorner))) {
        val mapHeight = size.height / 2
        drawRect(palette.paper)
        drawRect(palette.land, size = Size(size.width, mapHeight))
        val roadStart = Offset(0f, mapHeight * ROAD_ENTRY)
        drawLine(palette.road, roadStart, Offset(size.width, mapHeight * ROAD_EXIT), 8.dp.toPx())
        drawCircle(palette.tasted, 8.dp.toPx(), Offset(size.width / 2, mapHeight / 2))
        val inset = PreviewInset.toPx()
        val pillTop = mapHeight + inset
        val pillHeight = size.height - pillTop - inset
        val split = size.width * BUTTON_START
        drawPill(palette.wash, Offset(inset, pillTop), Size(split - inset - inset / 2, pillHeight))
        drawPill(palette.button, Offset(split, pillTop), Size(size.width - split - inset, pillHeight))
        val corner = CornerRadius(PreviewCorner.toPx())
        drawRoundRect(palette.muted, cornerRadius = corner, style = Stroke(2.dp.toPx()))
    }
}

private fun DrawScope.drawPill(color: Color, topLeft: Offset, size: Size) =
    drawRoundRect(color, topLeft, size, CornerRadius(size.height / 2))

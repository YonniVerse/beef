package mg.beef.app.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlin.math.abs

val SegmentsShape = RoundedCornerShape(24.dp)

private val PillInset = 2.dp
private const val SHADOW_ALPHA = 0.14f

/** [TABS] change ce que montre l'écran ; les autres répondent à une question. [ON_TINT] sert sur une page teintée. */
enum class SegmentStyle(val role: Role, val pillInset: Dp, val textMargin: Dp = 6.dp) {
    MAIN(Role.RadioButton, 0.dp),
    TABS(Role.Tab, PillInset),
    ON_TINT(Role.RadioButton, PillInset, textMargin = 2.dp)
}

private class SegmentColors(val track: Color, val text: Color, val pill: Color, val selectedText: Color)

/** Un choix parmi quelques-uns, de même largeur. La pastille glisse jusqu'au choix. */
@Composable
fun Segments(
    labels: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    style: SegmentStyle = SegmentStyle.MAIN,
    describe: (Int) -> String = labels::get
) {
    val position = animateFloatAsState(
        targetValue = (selected ?: 0).toFloat(),
        animationSpec = if (BeefMotion.isAllowed()) BeefMotion.segment() else snap(),
        label = "SegmentPosition"
    )
    val colors = style.colors()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(SegmentsShape)
            .background(colors.track)
            .drawBehind { if (selected != null) drawPill(position.value, labels.size, colors.pill, style) }
            .selectableGroup()
    ) {
        labels.forEachIndexed { index, label ->
            SegmentItem(index, label, selected, { position.value }, colors, style, { onSelect(index) }, describe(index))
        }
    }
}

@Composable
private fun RowScope.SegmentItem(
    index: Int,
    label: String,
    selected: Int?,
    position: () -> Float,
    colors: SegmentColors,
    style: SegmentStyle,
    onSelect: () -> Unit,
    describe: String
) {
    val interactions = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .weight(1f)
            .pressableScale(interactions)
            .selectable(
                selected = index == selected,
                role = style.role,
                interactionSource = interactions,
                indication = null,
                onClick = onSelect
            )
            .semantics { contentDescription = describe }
            .focusRing(interactions, colors.selectedText, SegmentsShape)
            .heightIn(min = 52.dp)
            .padding(horizontal = style.textMargin, vertical = 8.dp)
    ) {
        BasicText(
            text = label,
            style = style.textStyle().copy(textAlign = TextAlign.Center),
            color = {
                val selectedFraction = if (selected == null) {
                    0f
                } else {
                    (1f - abs(position() - index)).coerceIn(0f, 1f)
                }
                lerp(colors.text, colors.selectedText, selectedFraction)
            }
        )
    }
}

private fun DrawScope.drawPill(position: Float, count: Int, color: Color, style: SegmentStyle) {
    val inset = style.pillInset.toPx()
    val width = size.width / count
    val corner = Offset(position * width + inset, inset)
    val pill = Size(width - 2 * inset, size.height - 2 * inset)
    val radius = CornerRadius(24.dp.toPx() - inset)
    if (style == SegmentStyle.TABS) {
        drawRoundRect(Color.Black.copy(alpha = SHADOW_ALPHA), corner + Offset(0f, 1.dp.toPx()), pill, radius)
    }
    drawRoundRect(color, corner, pill, radius)
}

/** À trois réponses sur la largeur, un texte agrandi sans limite se couperait au milieu d'un mot. */
@Composable
private fun SegmentStyle.textStyle(): TextStyle =
    if (this == SegmentStyle.ON_TINT) BeefText.day.copy(lineHeight = 1.2.em) else BeefText.label

@Composable
private fun SegmentStyle.colors(): SegmentColors = when (this) {
    SegmentStyle.MAIN -> SegmentColors(
        track = ColorPair.FIELD.background,
        text = ColorPair.FIELD.foreground,
        pill = ColorPair.SELECTED.background,
        selectedText = ColorPair.SELECTED.foreground
    )

    SegmentStyle.TABS -> SegmentColors(
        track = ColorPair.SECONDARY_FIELD.background,
        text = ColorPair.SECONDARY_FIELD.foreground,
        pill = ColorPair.BODY.background,
        selectedText = ColorPair.BODY.foreground
    )

    SegmentStyle.ON_TINT -> SegmentColors(
        track = TintedPage.selectedTab,
        text = TintedPage.text,
        pill = TintedPage.button,
        selectedText = TintedPage.buttonText
    )
}

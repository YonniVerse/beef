package mg.beef.app.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val SegmentsShape = RoundedCornerShape(24.dp)

/** Un choix parmi quelques-uns, de même largeur. La pastille glisse jusqu'au choix. */
@Composable
fun Segments(
    labels: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    describe: (Int) -> String = labels::get
) {
    val position = animateFloatAsState((selected ?: 0).toFloat(), BeefMotion.state())
    val pill = ColorPair.BUTTON.background
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(SegmentsShape)
            .background(ColorPair.FIELD.background)
            .drawBehind {
                if (selected == null) return@drawBehind
                val width = size.width / labels.size
                drawRoundRect(
                    pill,
                    Offset(position.value * width, 0f),
                    Size(width, size.height),
                    CornerRadius(24.dp.toPx())
                )
            }
            .selectableGroup()
    ) {
        labels.forEachIndexed { index, label ->
            val isSelected = index == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .selectable(isSelected, role = Role.RadioButton) { onSelect(index) }
                    .semantics { contentDescription = describe(index) }
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                val color = if (isSelected) ColorPair.BUTTON.foreground else ColorPair.FIELD.foreground
                Text(label, color = color, style = BeefText.label, textAlign = TextAlign.Center)
            }
        }
    }
}

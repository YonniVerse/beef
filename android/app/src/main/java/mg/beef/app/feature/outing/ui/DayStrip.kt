package mg.beef.app.feature.outing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.focusRing
import mg.beef.app.core.ui.pressableScale

val PlanChipShape = RoundedCornerShape(20.dp)

/** Le jour choisi s'ouvre à l'écran, avec celui d'avant pour montrer que la bande défile. */
@Composable
fun DayStrip(days: List<LocalDate>, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    val list = rememberLazyListState((days.indexOf(selected) - 1).coerceAtLeast(0))
    // Un jour lointain vient du calendrier : la bande y va, sinon rien n'y semblerait choisi.
    LaunchedEffect(selected, days) {
        val index = days.indexOf(selected)
        val isVisible = list.layoutInfo.visibleItemsInfo.any { it.index == index }
        if (index >= 0 && !isVisible) list.scrollToItem((index - 1).coerceAtLeast(0))
    }
    LazyRow(
        state = list,
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.selectableGroup()
    ) {
        items(days, key = LocalDate::toEpochDay) { day -> DayChip(day, day == selected) { onSelect(day) } }
    }
}

@Composable
private fun DayChip(day: LocalDate, isSelected: Boolean, onSelect: () -> Unit) {
    val colors = if (isSelected) ColorPair.SELECTED else ColorPair.FIELD
    val name = day.dayTitle()
    val interactions = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .pressableScale(interactions)
            .clip(PlanChipShape)
            .background(colors.background)
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                interactionSource = interactions,
                indication = null,
                onClick = onSelect
            )
            .semantics { contentDescription = name }
            .focusRing(interactions, colors.foreground, PlanChipShape)
            .widthIn(min = 52.dp)
            .heightIn(min = 56.dp)
            .padding(6.dp)
    ) {
        Text(
            text = day.shortWeekday(),
            color = colors.foreground,
            style = BeefText.attribution,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = day.dayOfMonth.toString(),
            color = colors.foreground,
            style = BeefText.action,
            fontWeight = FontWeight.Bold
        )
    }
}

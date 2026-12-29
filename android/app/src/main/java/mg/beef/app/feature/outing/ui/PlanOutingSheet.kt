package mg.beef.app.feature.outing.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalDateTime
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.MomentDayPicker
import mg.beef.app.core.ui.MomentTimePicker
import mg.beef.app.feature.outing.domain.CalendarMeal
import mg.beef.app.feature.outing.domain.OutingMoment
import mg.beef.app.feature.outing.domain.PlanStart
import mg.beef.app.feature.outing.domain.daysToPropose
import mg.beef.app.feature.place.domain.Place

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanOutingSheet(
    start: PlanStart,
    places: List<Place>,
    meals: List<CalendarMeal>,
    onDismiss: () -> Unit,
    onSave: (LocalDateTime, String?) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp),
        containerColor = ColorPair.BODY.background,
        contentColor = ColorPair.BODY.foreground
    ) {
        PlanOutingContent(start, places, meals, onSave)
    }
}

/** Seuls les choix défilent quand le texte est grand : le bouton reste sous le pouce. */
@Composable
fun ColumnScope.PlanOutingContent(
    start: PlanStart,
    places: List<Place>,
    meals: List<CalendarMeal>,
    onSave: (LocalDateTime, String?) -> Unit
) {
    val openedAt = remember { LocalDateTime.now() }
    var day by rememberSaveable { mutableStateOf(start.moment.notBefore(openedAt).day) }
    var time by rememberSaveable { mutableStateOf(start.moment.notBefore(openedAt).time) }
    var placeId by rememberSaveable { mutableStateOf(start.placeId) }
    val moment = OutingMoment(day, time)
    val change = { new: OutingMoment ->
        val open = new.notBefore(LocalDateTime.now())
        day = open.day
        time = open.time
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
    ) {
        val sides = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        Text(
            text = stringResource(if (start.isChange) R.string.outing_edit_title else R.string.outing_plan_title),
            style = BeefText.sheetTitle,
            modifier = sides.semantics { heading() }
        )
        val proposedDays = remember { daysToPropose(day, openedAt) }
        val visibleDays = remember(proposedDays, day) { (proposedDays + day).distinct().sorted() }
        MomentChoice(moment, visibleDays, change)
        PlacePicks(places, meals, placeId) { placeId = it }
        if (!start.isChange) {
            Text(stringResource(R.string.outing_notice), sides, color = ColorPair.SECONDARY.foreground)
        }
    }
    BeefButton(
        text = stringResource(if (start.isChange) R.string.outing_save_changes else R.string.outing_save_action),
        onClick = { onSave(moment.notBefore(LocalDateTime.now()).dateTime, placeId) },
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
    )
}

@Composable
private fun MomentChoice(moment: OutingMoment, days: List<LocalDate>, onChange: (OutingMoment) -> Unit) {
    val sides = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(sides, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(moment.day.dayTitle(), style = BeefText.label)
            MomentDayPicker(
                date = moment.day,
                label = stringResource(R.string.record_day_label),
                minDate = LocalDate.now(),
                compact = true
            ) { onChange(moment.copy(day = it)) }
        }
        DayStrip(days, moment.day) { onChange(moment.copy(day = it)) }
    }
    MomentTimePicker(
        moment.time,
        stringResource(R.string.outing_time_label),
        sides
    ) { onChange(moment.copy(time = it)) }
}

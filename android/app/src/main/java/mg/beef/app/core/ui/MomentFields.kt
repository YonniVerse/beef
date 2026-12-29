package mg.beef.app.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import mg.beef.app.R

private val MomentFieldShape = RoundedCornerShape(24.dp)
private const val LARGEST_CLOCK_TEXT = 1.3f

/** Jour et heure communs au repas et à la sortie. Les bornes sont celles du cas d'usage appelant. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomentFields(
    moment: LocalDateTime,
    dayLabel: String,
    timeLabel: String,
    modifier: Modifier = Modifier,
    minDate: LocalDate? = null,
    maxDate: LocalDate? = null,
    showDay: Boolean = true,
    showTime: Boolean = true,
    onChange: (LocalDateTime) -> Unit
) {
    if (isLargeText()) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (showDay) {
                MomentDayPicker(moment.toLocalDate(), dayLabel, Modifier.fillMaxWidth(), minDate, maxDate) { selected ->
                    onChange(LocalDateTime.of(selected, moment.toLocalTime()))
                }
            }
            if (showTime) {
                MomentTimePicker(moment.toLocalTime(), timeLabel, Modifier.fillMaxWidth()) { selected ->
                    onChange(LocalDateTime.of(moment.toLocalDate(), selected))
                }
            }
        }
    } else {
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (showDay) {
                MomentDayPicker(moment.toLocalDate(), dayLabel, Modifier.weight(1f), minDate, maxDate) { selected ->
                    onChange(LocalDateTime.of(selected, moment.toLocalTime()))
                }
            }
            if (showTime) {
                MomentTimePicker(moment.toLocalTime(), timeLabel, Modifier.weight(1f)) { selected ->
                    onChange(LocalDateTime.of(moment.toLocalDate(), selected))
                }
            }
        }
    }
}

/** Accès au calendrier, utilisable dans la ligne de titre d'une sortie. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MomentDayPicker(
    date: LocalDate,
    label: String,
    modifier: Modifier = Modifier,
    minDate: LocalDate? = null,
    maxDate: LocalDate? = null,
    compact: Boolean = false,
    onChange: (LocalDate) -> Unit
) {
    var picker by rememberSaveable { mutableStateOf(false) }
    val selectableDates = remember(minDate, maxDate) { DateBounds(minDate, maxDate) }
    val state = rememberFrenchDatePickerState(date.boundedBy(minDate, maxDate), minDate, maxDate, selectableDates)
    MomentField(
        label = label,
        value = formatDay(date),
        icon = R.drawable.ic_calendar,
        modifier = modifier,
        compact = compact,
        onClick = {
            val bounded = date.boundedBy(minDate, maxDate)
            state.selectedDateMillis = pickerMillisFor(bounded)
            state.displayedMonthMillis = pickerMillisFor(bounded)
            picker = true
        }
    )
    if (picker) {
        DateDialog(
            state = state,
            onDismiss = { picker = false },
            onChoose = { selected ->
                onChange(selected)
                picker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MomentTimePicker(
    time: LocalTime,
    label: String,
    modifier: Modifier = Modifier,
    onChange: (LocalTime) -> Unit
) {
    var picker by rememberSaveable { mutableStateOf(false) }
    val state = rememberTimePickerState(time.hour, time.minute, is24Hour = true)
    MomentField(
        label = label,
        value = "%02d:%02d".format(time.hour, time.minute),
        icon = R.drawable.ic_clock,
        modifier = modifier,
        onClick = {
            state.hour = time.hour
            state.minute = time.minute
            picker = true
        }
    )
    if (picker) {
        TimeDialog(state, onDismiss = { picker = false }) { hour, minute ->
            onChange(LocalTime.of(hour, minute))
            picker = false
        }
    }
}

@Composable
private fun MomentField(
    label: String,
    value: String,
    icon: Int,
    modifier: Modifier,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val fieldModifier = modifier
        .pressable(onClick, interactions = interactions)
        .background(ColorPair.FIELD.background, MomentFieldShape)
        .focusRing(interactions, ColorPair.FIELD.foreground, MomentFieldShape)
        .semantics {
            contentDescription = "$label, $value"
            role = Role.Button
        }
    if (compact) {
        Box(contentAlignment = Alignment.Center, modifier = fieldModifier.size(52.dp)) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = ColorPair.FIELD.foreground,
                modifier = Modifier.size(24.dp)
            )
        }
        return
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = fieldModifier.heightIn(min = 92.dp).padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = ColorPair.FIELD.foreground,
                modifier = Modifier.size(24.dp)
            )
            Text(label, color = ColorPair.FIELD.foreground, style = BeefText.label)
        }
        Text(value, color = ColorPair.FIELD.foreground, fontSize = 24.sp, style = BeefText.action)
    }
}

/** Sans titre ni saisie au clavier : le mois et les jours suffisent, et rien n'y dépend de la langue du téléphone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDialog(state: DatePickerState, onDismiss: () -> Unit, onChoose: (LocalDate) -> Unit) {
    val colors = DatePickerDefaults.colors(containerColor = ColorPair.BODY.background)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            DialogButton(R.string.moment_choose, isEnabled = state.selectedDateMillis != null) {
                state.selectedDateMillis?.let { onChoose(localDateFromPickerMillis(it)) }
            }
        },
        dismissButton = { DialogButton(R.string.moment_cancel, onClick = onDismiss) },
        colors = colors
    ) {
        DatePicker(state, colors = colors, title = null, headline = null, showModeToggle = false)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(state: TimePickerState, onDismiss: () -> Unit, onChoose: (Int, Int) -> Unit) {
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.record_hour_label), style = BeefText.label) },
        confirmButton = { DialogButton(R.string.moment_choose) { onChoose(state.hour, state.minute) } },
        dismissButton = { DialogButton(R.string.moment_cancel, onClick = onDismiss) },
        containerColor = ColorPair.BODY.background
    ) {
        // Le cadran a une taille fixe : plus grands, ses nombres se chevaucheraient.
        val density = LocalDensity.current
        val limited = Density(density.density, density.fontScale.coerceAtMost(LARGEST_CLOCK_TEXT))
        CompositionLocalProvider(LocalDensity provides limited) { TimePicker(state, colors = clockColors()) }
    }
}

@Composable
private fun DialogButton(@StringRes text: Int, isEnabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick, enabled = isEnabled) { Text(stringResource(text), style = BeefText.action) }
}

/** Ce qu'on règle, heure ou minutes, se voit comme tout autre choix de l'app. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun clockColors() = TimePickerDefaults.colors(
    timeSelectorSelectedContainerColor = ColorPair.SELECTED.background,
    timeSelectorSelectedContentColor = ColorPair.SELECTED.foreground,
    timeSelectorContainerColor = ColorPair.FIELD.background,
    timeSelectorContentColor = ColorPair.FIELD.foreground
)

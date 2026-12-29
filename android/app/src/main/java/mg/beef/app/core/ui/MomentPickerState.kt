package mg.beef.app.core.ui

import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val NO_SELECTED_DATE = Long.MIN_VALUE

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberFrenchDatePickerState(
    initialDate: LocalDate,
    minDate: LocalDate?,
    maxDate: LocalDate?,
    selectableDates: SelectableDates
): DatePickerState {
    val saver = remember(minDate, maxDate, selectableDates) {
        Saver<DatePickerState, List<Long>>(
            save = { state -> listOf(state.selectedDateMillis ?: NO_SELECTED_DATE, state.displayedMonthMillis) },
            restore = { values ->
                DatePickerState(
                    locale = Locale.FRANCE,
                    initialSelectedDateMillis = values[0].takeUnless { it == NO_SELECTED_DATE },
                    initialDisplayedMonthMillis = values[1],
                    selectableDates = selectableDates
                )
            }
        )
    }
    return rememberSaveable(minDate, maxDate, saver = saver) {
        DatePickerState(
            locale = Locale.FRANCE,
            initialSelectedDateMillis = pickerMillisFor(initialDate),
            initialDisplayedMonthMillis = pickerMillisFor(initialDate),
            selectableDates = selectableDates
        )
    }
}

internal fun localDateFromPickerMillis(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

internal fun pickerMillisFor(date: LocalDate): Long = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal class DateBounds(private val minDate: LocalDate?, private val maxDate: LocalDate?) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
        val day = localDateFromPickerMillis(utcTimeMillis)
        return (minDate == null || day >= minDate) && (maxDate == null || day <= maxDate)
    }

    override fun isSelectableYear(year: Int): Boolean =
        (minDate == null || year >= minDate.year) && (maxDate == null || year <= maxDate.year)
}

internal fun formatDay(date: LocalDate): String {
    val pattern = if (date.year == LocalDate.now().year) "d MMMM" else "d MMMM yyyy"
    return date.format(DateTimeFormatter.ofPattern(pattern, Locale.FRANCE))
}

internal fun LocalDate.boundedBy(minDate: LocalDate?, maxDate: LocalDate?): LocalDate = when {
    minDate != null && this < minDate -> minDate
    maxDate != null && this > maxDate -> maxDate
    else -> this
}

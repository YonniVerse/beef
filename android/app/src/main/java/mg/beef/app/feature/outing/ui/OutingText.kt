package mg.beef.app.feature.outing.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAccessor
import java.util.Locale
import mg.beef.app.R
import mg.beef.app.feature.meal.ui.dayText
import mg.beef.app.feature.meal.ui.hourText
import mg.beef.app.feature.outing.domain.OutingAnswer
import mg.beef.app.feature.place.domain.Place

private val Month = DateTimeFormatter.ofPattern("LLLL", Locale.FRENCH)
private val MonthAndYear = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.FRENCH)
private val ShortMonth = DateTimeFormatter.ofPattern("LLL", Locale.FRENCH)
private val Day = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)
private val ShortWeekday = DateTimeFormatter.ofPattern("EEE", Locale.FRENCH)
private val WeekdayAndNumber = DateTimeFormatter.ofPattern("EEEE d", Locale.FRENCH)

private fun DateTimeFormatter.title(moment: TemporalAccessor) = format(moment).replaceFirstChar(Char::uppercase)

fun YearMonth.title(): String = MonthAndYear.title(this)

fun YearMonth.shortTitle(): String = ShortMonth.title(this)

fun YearMonth.inSentence(): String = format(Month)

fun LocalDate.dayTitle(): String = Day.title(this)

fun LocalDate.shortWeekday(): String = format(ShortWeekday)

fun LocalDate.weekdayAndNumber(): String = format(WeekdayAndNumber)

@Composable
fun LocalDateTime.momentText(): String = stringResource(R.string.outing_moment, dayText(), unbrokenHour())

/** « 19 h 30 » ne se coupe pas en fin de ligne. */
fun LocalDateTime.unbrokenHour(): String = hourText().replace(' ', '\u00A0')

@Composable
fun List<Place>.outingTitle(placeId: String?): String =
    find { it.id == placeId }?.name ?: stringResource(R.string.outing_place_unknown)

@get:StringRes
val OutingAnswer.choice: Int
    get() = when (this) {
        OutingAnswer.PRESENT -> R.string.outing_present
        OutingAnswer.MAYBE -> R.string.outing_maybe
        OutingAnswer.ABSENT -> R.string.outing_absent
    }

@get:StringRes
val OutingAnswer?.stateText: Int
    get() = when (this) {
        OutingAnswer.PRESENT -> R.string.outing_member_present
        OutingAnswer.MAYBE -> R.string.outing_maybe
        OutingAnswer.ABSENT -> R.string.outing_member_absent
        null -> R.string.outing_member_pending
    }

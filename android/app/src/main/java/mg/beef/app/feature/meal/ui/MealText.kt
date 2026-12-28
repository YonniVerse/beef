package mg.beef.app.feature.meal.ui

import androidx.annotation.StringRes
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import mg.beef.app.R
import mg.beef.app.feature.meal.domain.Criterion
import mg.beef.app.feature.meal.domain.MealMode

private val Day = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)
private val Hour = DateTimeFormatter.ofPattern("H 'h' mm", Locale.FRENCH)

fun Long.toLocalDateTime(): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(this), ZoneId.systemDefault())

fun LocalDateTime.toMillis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

/** En début de ligne. */
fun LocalDateTime.dayText(): String = dayInSentence().replaceFirstChar(Char::uppercase)

fun LocalDateTime.dayInSentence(): String = format(Day)

fun LocalDateTime.hourText(): String = format(Hour)

@get:StringRes
val MealMode.label: Int
    get() = when (this) {
        MealMode.ON_SITE -> R.string.mode_on_site
        MealMode.TAKEAWAY -> R.string.mode_takeaway
        MealMode.DELIVERY -> R.string.mode_delivery
    }

@get:StringRes
val Criterion.label: Int
    get() = when (this) {
        Criterion.QUANTITY -> R.string.criterion_quantity
        Criterion.PRICE -> R.string.criterion_price
        Criterion.AMBIANCE -> R.string.criterion_ambiance
        Criterion.WELCOME -> R.string.criterion_welcome
        Criterion.SERVICE -> R.string.criterion_service
    }

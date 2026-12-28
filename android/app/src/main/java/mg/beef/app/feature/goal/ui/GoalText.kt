package mg.beef.app.feature.goal.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import mg.beef.app.R
import mg.beef.app.feature.goal.domain.Goal
import mg.beef.app.feature.goal.domain.GoalPeriod
import mg.beef.app.feature.goal.domain.GoalPlan
import mg.beef.app.feature.goal.domain.GoalProblem
import mg.beef.app.feature.goal.domain.GoalProgress
import mg.beef.app.feature.meal.ui.toLocalDateTime
import mg.beef.app.feature.place.domain.Place

private val Month = DateTimeFormatter.ofPattern("MMMM", Locale.FRENCH)
private val ShortDay = DateTimeFormatter.ofPattern("d MMMM", Locale.FRENCH)
private const val NAMED_DISHES = 2

@Composable
fun GoalPlan.title(places: List<Place>): String = when (this) {
    is GoalPlan.Card -> places.find { it.id == placeId }?.let { stringResource(R.string.goal_card, it.name) }
        ?: stringResource(R.string.goal_card_unknown)

    is GoalPlan.Outings -> {
        // En lettres comme dans une phrase, en chiffres au-delà.
        val count = stringArrayResource(R.array.goal_counts).getOrNull(target - 1) ?: target.toString()
        val isMonthly = period == GoalPeriod.MONTH
        if (isWholeCrewRequired) {
            stringResource(if (isMonthly) R.string.goal_whole_month else R.string.goal_whole_year, count)
        } else {
            val text = if (isMonthly) R.plurals.goal_outings_month else R.plurals.goal_outings_year
            pluralStringResource(text, target, count.replaceFirstChar(Char::uppercase))
        }
    }
}

/** Où en est l'objectif. [nextOutingAt] est l'heure de la prochaine sortie prévue. */
@Composable
fun Goal.sentence(places: List<Place>, nextOutingAt: Long?): String {
    val progress = progress ?: return stringResource(R.string.goal_uncounted)
    return when (val chosen = plan) {
        is GoalPlan.Card -> cardSentence(progress, places.find { it.id == chosen.placeId })
        is GoalPlan.Outings -> outingsSentence(progress, chosen.period, nextOutingAt)
    }
}

@Composable
private fun outingsSentence(progress: GoalProgress, period: GoalPeriod, nextOutingAt: Long?): String {
    val today = LocalDate.now()
    val isMonthly = period == GoalPeriod.MONTH
    val restart = if (isMonthly) today.plusMonths(1).withDayOfMonth(1) else today.plusYears(1).withDayOfYear(1)
    val current = stringResource(R.string.goal_period, if (isMonthly) today.format(Month) else today.year.toString())
    val nextPeriod = stringResource(R.string.goal_period, restart.format(Month))
    if (progress.isAchieved) return stringResource(R.string.goal_done, current, nextPeriod)
    val outing = nextOutingAt?.toLocalDateTime()?.toLocalDate()?.takeIf { it < restart }
    val rest = outing?.let { stringResource(R.string.goal_next_outing, it.format(ShortDay)) }
        ?: stringResource(R.string.goal_restart, nextPeriod)
    return stringResource(R.string.goal_count, progress.count, progress.total, current, rest)
}

@Composable
private fun cardSentence(progress: GoalProgress, place: Place?): String = when {
    progress.total == 0 -> stringResource(R.string.goal_card_empty)

    progress.isAchieved -> stringResource(R.string.goal_card_done)

    else -> {
        val counted = pluralStringResource(R.plurals.goal_card_count, progress.count, progress.count, progress.total)
        listOfNotNull(counted, place?.waitingSentence()).joinToString(" ")
    }
}

/** Nomme un ou deux plats qui restent. */
@Composable
private fun Place.waitingSentence(): String? {
    val names = dishes.filter { it.isCounted && !it.isTasted }.take(NAMED_DISHES).map { it.name }
    return when (names.size) {
        0 -> null
        1 -> stringResource(R.string.goal_card_waiting_one, names[0])
        else -> stringResource(R.string.goal_card_waiting_two, names[0], names[1])
    }
}

@get:StringRes
val GoalProblem.message: Int
    get() = when (this) {
        GoalProblem.ALREADY_FOLLOWED -> R.string.goal_already_followed
        GoalProblem.TOO_MANY -> R.string.refusal_too_many_goals
    }

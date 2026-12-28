package mg.beef.app.feature.outing.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

private const val STEP_MINUTES = 30L
private const val DAYS_SHOWN = 21
private const val DAYS_BEFORE = 2L
private val Earliest = LocalTime.of(11, 0)
private val Latest = LocalTime.of(23, 0)
private val Usual = LocalTime.of(19, 30)

/** Moment proposé, réglé par demi-heure entre le déjeuner et la fin de soirée, jamais dans le passé. */
data class OutingMoment(val day: LocalDate, val time: LocalTime = Usual) {
    val dateTime: LocalDateTime get() = day.atTime(time)

    fun later(): OutingMoment = if (time >= Latest) this else copy(time = minOf(time.plusMinutes(STEP_MINUTES), Latest))

    fun earlier(now: LocalDateTime): OutingMoment =
        if (time <= Earliest) this else copy(time = maxOf(time.minusMinutes(STEP_MINUTES), Earliest)).notBefore(now)

    fun notBefore(now: LocalDateTime): OutingMoment {
        if (dateTime > now) return this
        val next = nextStep(now)
        return next?.let { OutingMoment(now.toLocalDate(), it) } ?: OutingMoment(now.toLocalDate().plusDays(1), time)
    }
}

/** D'où part une proposition. [isChange] : la sortie existe déjà. */
data class PlanStart(val moment: OutingMoment, val placeId: String? = null, val isChange: Boolean = false)

/** Prochaine demi-heure du jour, ou nul s'il est trop tard pour sortir aujourd'hui. */
private fun nextStep(now: LocalDateTime): LocalTime? {
    val steps = generateSequence(Earliest) { it.plusMinutes(STEP_MINUTES) }.takeWhile { it <= Latest }
    return steps.find { it > now.toLocalTime() }
}

/** Trois semaines autour du jour de départ, sans jour passé. */
fun daysToPropose(start: LocalDate, now: LocalDateTime): List<LocalDate> {
    val firstOpen = if (nextStep(now) == null) now.toLocalDate().plusDays(1) else now.toLocalDate()
    val first = maxOf(start.minusDays(DAYS_BEFORE), firstOpen)
    return List(DAYS_SHOWN) { first.plusDays(it.toLong()) }
}

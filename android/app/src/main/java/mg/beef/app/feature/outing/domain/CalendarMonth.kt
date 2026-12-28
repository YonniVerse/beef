package mg.beef.app.feature.outing.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private const val DAYS_PER_WEEK = 7

/** Semaines du lundi au dimanche. Une case nulle appartient au mois voisin. */
fun YearMonth.weeks(): List<List<LocalDate?>> {
    val blanks = List(atDay(1).dayOfWeek.ordinal) { null }
    val cells = blanks + (1..lengthOfMonth()).map(::atDay)
    return cells.chunked(DAYS_PER_WEEK) { week -> week + List(DAYS_PER_WEEK - week.size) { null } }
}

/** Ce que la bande a mangé et prévu un jour donné. Un déjeuner et un dîner font deux entrées. */
data class CalendarDay(
    val date: LocalDate,
    val meals: List<CalendarMeal> = emptyList(),
    val outings: List<PlannedOuting> = emptyList()
) {
    val count: Int get() = meals.size + outings.size
}

/** Range une fois pour toutes repas et sorties par jour : la grille les relit à chaque case. */
class Calendar(private val meals: List<CalendarMeal>, private val outings: List<PlannedOuting>) {
    private val mealsByDay = meals.sortedBy { it.eatenAt }.groupBy { it.eatenAt.toLocalDate() }
    private val outingsByDay = outings.sortedBy { it.plannedAt }.groupBy { it.plannedAt.toLocalDate() }

    fun day(date: LocalDate) = CalendarDay(date, mealsByDay[date].orEmpty(), outingsByDay[date].orEmpty())

    /** Sorties du mois encore à venir, la plus proche d'abord. */
    fun comingOutings(month: YearMonth, today: LocalDate): List<PlannedOuting> =
        outings.filter { YearMonth.from(it.plannedAt) == month && it.plannedAt.toLocalDate() >= today }
            .sortedBy { it.plannedAt }

    fun lastMealIn(month: YearMonth): CalendarMeal? =
        meals.filter { YearMonth.from(it.eatenAt) == month }.maxByOrNull { it.eatenAt }

    val lastMeal: CalendarMeal? get() = meals.maxByOrNull { it.eatenAt }

    /** Premier samedi libre du mois, sinon premier jour libre. Nul si le mois est passé ou plein. */
    fun dayToPlan(month: YearMonth, today: LocalDate): LocalDate? {
        val freeDays = (1..month.lengthOfMonth()).map(month::atDay).filter { it >= today && day(it).count == 0 }
        return freeDays.find { it.dayOfWeek == DayOfWeek.SATURDAY } ?: freeDays.firstOrNull()
    }
}

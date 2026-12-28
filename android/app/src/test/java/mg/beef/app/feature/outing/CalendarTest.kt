package mg.beef.app.feature.outing

import java.time.LocalDate
import java.time.YearMonth
import mg.beef.app.feature.outing.domain.Calendar
import mg.beef.app.feature.outing.domain.CalendarMeal
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.outing.domain.weeks
import mg.beef.app.feature.outing.ui.MonthSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val December = YearMonth.of(2026, 12)
private val Today = December.atDay(28)

class CalendarTest {
    private fun meal(id: String, day: LocalDate, hour: Int = 12) =
        CalendarMeal(id, "p1", "La Bouffe", day.atTime(hour, 0), thumbnailUrl = null)

    private fun outing(id: String, day: LocalDate, hour: Int = 19) =
        PlannedOuting(id, "u1", day.atTime(hour, 0), placeId = null)

    @Test
    fun `le mois se découpe en semaines du lundi au dimanche, sans jour des mois voisins`() {
        val weeks = December.weeks()

        assertEquals(listOf(null, 1, 2, 3, 4, 5, 6), weeks.first().map { it?.dayOfMonth })
        assertEquals(listOf(28, 29, 30, 31, null, null, null), weeks.last().map { it?.dayOfMonth })
        assertTrue(weeks.all { it.size == 7 })
        assertEquals(6, YearMonth.of(2026, 8).weeks().size)
        assertEquals(4, YearMonth.of(2027, 2).weeks().size)
    }

    @Test
    fun `un déjeuner, un dîner et une sortie du même jour se comptent ce jour-là seulement`() {
        val day = December.atDay(20)
        val meals = listOf(meal("soir", day, 20), meal("midi", day), meal("autre", December.atDay(12)))
        val calendar = Calendar(meals, listOf(outing("s1", day)))

        assertEquals(listOf("midi", "soir"), calendar.day(day).meals.map { it.id })
        assertEquals(listOf(3, 1, 0), listOf(20, 12, 13).map { calendar.day(December.atDay(it)).count })
    }

    @Test
    fun `le jour proposé est un samedi libre, jamais passé`() {
        val january = December.plusMonths(1)
        assertEquals(january.atDay(2), Calendar(emptyList(), emptyList()).dayToPlan(january, Today))
        val taken = Calendar(emptyList(), listOf(outing("s1", january.atDay(2))))
        assertEquals(january.atDay(9), taken.dayToPlan(january, Today))
        assertEquals("Plus de samedi en décembre", Today, taken.dayToPlan(December, Today))
        assertNull(taken.dayToPlan(December.minusMonths(1), Today))
    }

    @Test
    fun `sous la grille, les sorties à venir passent avant le dernier repas`() {
        val meals = listOf(meal("m1", December.atDay(12)), meal("m2", December.atDay(17)))
        val outings = listOf(outing("s2", December.atDay(31)), outing("s1", December.atDay(30)))

        val busy = MonthSummary.of(Calendar(meals, outings), December, Today, shownDay = null)
        assertEquals(listOf("s1", "s2") to emptyList<CalendarMeal>(), busy.outings.map { it.id } to busy.meals)

        val quiet = MonthSummary.of(Calendar(meals, emptyList()), December, Today, shownDay = null)
        assertEquals(listOf("m2"), quiet.meals.map { it.id })

        val empty = MonthSummary.of(Calendar(meals, outings), December.plusMonths(1), Today, shownDay = null)
        assertTrue(empty.isEmpty)
        assertEquals("m2", empty.lastMeal?.id)
    }
}

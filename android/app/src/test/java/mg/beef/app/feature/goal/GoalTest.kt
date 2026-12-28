package mg.beef.app.feature.goal

import mg.beef.app.feature.goal.domain.Goal
import mg.beef.app.feature.goal.domain.GoalPeriod
import mg.beef.app.feature.goal.domain.GoalPlan
import mg.beef.app.feature.goal.domain.GoalProblem
import mg.beef.app.feature.goal.domain.GoalProgress
import mg.beef.app.feature.goal.domain.problemOf
import mg.beef.app.feature.goal.ui.GoalForm
import mg.beef.app.feature.goal.ui.goalCandidates
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoalTest {
    private val yearly = GoalPlan.Outings(1, GoalPeriod.YEAR, isWholeCrewRequired = true)
    private val goals = listOf(Goal("g1", yearly, null), Goal("g2", GoalPlan.Card("p1"), null))

    @Test
    fun `le même objectif ne se choisit pas deux fois`() {
        assertEquals(GoalProblem.ALREADY_FOLLOWED, goals.problemOf(yearly))
        assertNull(goals.problemOf(yearly, editedId = "g1"))
        assertEquals(GoalProblem.ALREADY_FOLLOWED, goals.problemOf(yearly, editedId = "g2"))
        assertNull(goals.problemOf(GoalPlan.Card("p2")))
    }

    @Test
    fun `le vingt et unième objectif est retenu, pas la correction d'un des vingt`() {
        val full = List(20) { Goal("g$it", GoalPlan.Card("p$it"), null) }

        assertEquals(GoalProblem.TOO_MANY, full.problemOf(yearly))
        assertNull(full.problemOf(yearly, editedId = "g0"))
    }

    @Test
    fun `la barre reste pleine au-delà du nombre voulu et vide pour une carte non relevée`() {
        assertEquals(1f, GoalProgress(count = 5, total = 4, isAchieved = true).fraction)
        assertEquals(0f, GoalProgress(count = 0, total = 0, isAchieved = false).fraction)
    }

    @Test
    fun `une carte sans lieu choisi ne se valide pas`() {
        assertNull(GoalForm(isCard = true).plan)
        assertEquals(yearly, GoalForm.of(null).plan)
        assertEquals(GoalPlan.Card("p1"), GoalForm.of(GoalPlan.Card("p1")).plan)
    }

    @Test
    fun `les cartes entamées viennent d'abord, les lieux masqués et sans carte ne se proposent pas`() {
        val pizza = Dish("d1", "Reine", DishCategory.PIZZA)
        fun place(id: String, vararg dishes: Dish) =
            Place(id, id, PlaceType.BAR, CityArea.center, dishes = dishes.toList())
        val places = listOf(
            place("neuf", pizza),
            place("entame", pizza.copy(isTasted = true)),
            place("sans-carte"),
            place("masque", pizza).copy(isHidden = true)
        )

        assertEquals(listOf("entame", "neuf"), places.goalCandidates("", null).map { it.id })
        assertEquals(listOf("sans-carte"), places.goalCandidates("sans", null).map { it.id })
    }
}

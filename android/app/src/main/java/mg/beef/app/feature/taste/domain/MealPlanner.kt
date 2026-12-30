package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishSize

/** Une assiette retenue, et ce que chacun de ceux qui la mangent en pense. */
internal class ServedPlate(val dish: Dish, val size: DishSize, val eaters: List<Pair<PersonTaste, DishAppeal>>)

/** Le repas du groupe dans un lieu. [liking] : l'avis du groupe. */
internal class MealPlan(val plates: List<ServedPlate>, val liking: Double)

/** Compose le repas d'un groupe : des pizzas à partager si on le demande et si c'est possible, sinon un plat chacun. */
internal class MealPlanner(
    private val judge: DishJudge,
    private val people: List<PersonTaste>,
    private val request: PlaceRequest
) {
    /** Rend `null` si quelqu'un n'a rien à manger, ou si le budget ne suffit pas. */
    fun plan(card: List<ReadDish>): MealPlan? {
        val own = people.map { judge.findOptions(card, it) }
        val pizzas = if (request.isShared && people.size > 1) judge.findPizzas(card, people) else emptyList()
        val budget = request.budget ?: return pizzas.share(Long.MAX_VALUE) ?: own.serve(Long.MAX_VALUE)
        val total = budget.totalFor(people.size)
        val allowed = own.map { options -> options.filter { !budget.isPerPerson || it.price <= budget.ariary } }
        // Les prix connus d'abord ; les inconnus ne servent que s'ils ne suffisent pas.
        return pizzas.filter { it.size.price != null }.share(total)
            ?: allowed.map { options -> options.filter { it.size.price != null } }.serve(total)
            ?: pizzas.map { it.weighPrice() }.share(total)
            ?: allowed.map { options -> options.map { it.weighPrice() } }.serve(total)
    }

    private fun List<List<MealOption>>.serve(budget: Long): MealPlan? = GroupPlanner(this, budget).plan()?.let { plan ->
        val plates = people.zip(plan) { person, meal ->
            ServedPlate(meal.dish, meal.size, listOf(person to meal.appeal))
        }
        MealPlan(plates, plan.map { it.liking }.toGroupLiking())
    }

    /** À deux, une pizza suffit quand le budget n'en permet pas deux. */
    private fun List<PizzaOption>.share(budget: Long): MealPlan? {
        if (isEmpty()) return null
        return share(budget, ::countPizzas) ?: if (people.size == PIZZA_EATERS) share(budget) { 1 } else null
    }

    private fun List<PizzaOption>.share(budget: Long, countFor: (tableSize: Int) -> Int): MealPlan? {
        val tables = people.indices.toList().toTables()
        val options = tables.map { TablePlanner(this, it, countFor(it.size)).findOptions(budget) }
        val plan = GroupPlanner(options, budget).plan() ?: return null
        val plates = plan.flatMap { it.pizzas }.map { shared ->
            val eaters = shared.eaters.map { people[it] to checkNotNull(shared.pizza.appeals[it]) }
            ServedPlate(shared.pizza.dish, shared.pizza.size, eaters)
        }
        return MealPlan(plates, plan.map { it.liking }.toGroupLiking())
    }
}

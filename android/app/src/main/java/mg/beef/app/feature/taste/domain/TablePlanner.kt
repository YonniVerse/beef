package mg.beef.app.feature.taste.domain

/** Une pizza sur la table, et les deux personnes qui la partagent, par leur rang dans le groupe. */
internal class SharedPizza(val pizza: PizzaOption, val eaters: List<Int>)

/** Les pizzas d'une tablée. */
internal class TableChoice(val pizzas: List<SharedPizza>, override val price: Long, override val liking: Double) :
    PlanChoice

/**
 * Les pizzas d'une tablée de deux à quatre [people], toutes différentes. Chaque pizza se partage à deux, chacun mange
 * dans une ou deux. Toutes les combinaisons sont essayées, sauf celles qu'une autre bat à coup sûr.
 */
internal class TablePlanner(pizzas: List<PizzaOption>, private val people: List<Int>, private val pizzaCount: Int) {
    private val options = pizzas.keepUseful()
    private val seatings = findSeatings(people.size, pizzaCount)
    private val bestByPrice = mutableMapOf<Long, TableChoice>()

    /** La meilleure tablée pour chaque prix, sans dépasser [budget]. */
    fun findOptions(budget: Long): List<TableChoice> {
        bestByPrice.clear()
        extend(emptyList(), from = 0, left = budget)
        return bestByPrice.values.toList()
    }

    private fun extend(chosen: List<PizzaOption>, from: Int, left: Long) {
        if (chosen.size == pizzaCount) {
            seat(chosen)
            return
        }
        for (index in from..options.lastIndex) {
            val option = options[index]
            if (option.price <= left && chosen.none { it.dish.id == option.dish.id }) {
                extend(chosen + option, index + 1, left - option.price)
            }
        }
    }

    /** Qui mange quoi : la répartition qui plaît le plus. */
    private fun seat(chosen: List<PizzaOption>) {
        val price = chosen.sumOf { it.price }
        var best = bestByPrice[price]?.liking ?: Double.NEGATIVE_INFINITY
        var bestSeating: List<List<Int>>? = null
        seatings.forEach { seating ->
            val liking = likingOf(chosen, seating)
            if (liking > best) {
                best = liking
                bestSeating = seating
            }
        }
        val portions = bestSeating ?: return
        val shared = chosen.mapIndexed { index, pizza ->
            SharedPizza(pizza, people.filterIndexed { person, _ -> index in portions[person] })
        }
        bestByPrice[price] = TableChoice(shared, price, best)
    }

    /** Qui mange dans deux pizzas en pense la moyenne des deux. Sans liste : ce calcul revient des milliers de fois. */
    private fun likingOf(chosen: List<PizzaOption>, seating: List<List<Int>>): Double {
        var sum = 0.0
        var lowest = Double.POSITIVE_INFINITY
        for (person in people.indices) {
            val portions = seating[person]
            var liking = 0.0
            for (portion in portions) liking += chosen[portion].likings[people[person]]
            liking /= portions.size
            sum += liking
            lowest = minOf(lowest, liking)
        }
        return blendLiking(sum / people.size, lowest)
    }

    /**
     * Une pizza battue par autant d'autres qu'il y en a sur la table ne sert jamais : l'une d'elles est libre pour la
     * remplacer, sans coûter plus ni plaire moins à personne.
     */
    private fun List<PizzaOption>.keepUseful(): List<PizzaOption> = filterIndexed { index, option ->
        val better = filterIndexed { rank, other -> rank != index && other.beats(option, isFirst = rank < index) }
            .mapTo(mutableSetOf()) { it.dish.id }
        option.dish.id !in better && better.size < pizzaCount
    }

    private fun PizzaOption.beats(other: PizzaOption, isFirst: Boolean): Boolean {
        if (price > other.price || people.any { likings[it] < other.likings[it] }) return false
        // À égalité parfaite, l'ordre de la carte tranche.
        return isFirst || price < other.price || people.any { likings[it] > other.likings[it] }
    }
}

/** Toutes les façons de partager : pour chaque personne, le rang de ses pizzas. */
private fun findSeatings(personCount: Int, pizzaCount: Int): List<List<List<Int>>> {
    val portions = (0 until pizzaCount).flatMap { first ->
        listOf(listOf(first)) + (first + 1 until pizzaCount).map { listOf(first, it) }
    }
    return (1..personCount).fold(listOf(emptyList<List<Int>>())) { seatings, _ ->
        seatings.flatMap { seating -> portions.map { seating.plusElement(it) } }
    }.filter { seating -> (0 until pizzaCount).all { pizza -> seating.count { pizza in it } == PIZZA_EATERS } }
}

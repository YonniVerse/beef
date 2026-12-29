package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishSize

/** Un plat possible pour une personne, dans une taille. Un prix inconnu compte pour zéro : total « au moins ». */
internal class MealOption(val dish: Dish, val size: DishSize, val appeal: DishAppeal, val liking: Double) {
    val price: Long = size.price ?: 0
}

/**
 * Un plat par personne, pour la plus grande envie du groupe sans dépasser [budget], en ariary. Le résultat est le
 * meilleur possible, à [TasteSettings.SMALLEST_SLOT] près : aucun autre partage du budget ne fait mieux.
 */
internal class GroupPlanner(options: List<List<MealOption>>, private val budget: Long) {
    private val choices = options.map { it.keepUnbeaten() }
    private val slot = choices.flatten().findSlot(budget)
    private val slotCount = (budget / slot).toInt()

    /** Rend `null` si quelqu'un n'a aucun plat, ou si même les moins chers dépassent le budget. */
    fun plan(): List<MealOption>? {
        if (budget < 0 || choices.isEmpty() || choices.any { it.isEmpty() }) return null
        val favorites = choices.map { it.last() }
        // Chacun a son plat préféré : aucun calcul à faire.
        return if (favorites.sumOf { it.price } <= budget) favorites else fillSlots(choices)?.let(::raiseLeastHappy)
    }

    /**
     * Le plus petit contentement ne s'additionne pas : on l'impose, du plus haut au plus bas, et on garde le meilleur.
     * Inutile de continuer quand même la meilleure moyenne ne rattraperait plus.
     */
    private fun raiseLeastHappy(happiest: List<MealOption>): List<MealOption> {
        val bestAverage = happiest.map { it.liking }.average()
        var best = happiest
        findFloors(happiest).takeWhile { blendLiking(bestAverage, it) > best.groupLiking() + TasteSettings.SAME }
            .mapNotNull { floor -> fillSlots(choices.map { list -> list.filter { it.liking >= floor } }) }
            .forEach { if (it.groupLiking() > best.groupLiking() + TasteSettings.SAME) best = it }
        return best
    }

    /** Une suite paresseuse : chaque plan trouvé peut arrêter la recherche. */
    private fun findFloors(happiest: List<MealOption>): Sequence<Double> {
        val lowest = happiest.minOf { it.liking }
        val highest = choices.minOf { it.last().liking }
        return choices.flatten().map { it.liking }.filter { it > lowest && it <= highest }
            .distinct().sortedDescending().asSequence()
    }

    /** Programmation dynamique : pour chaque dépense possible, la plus grande envie des premières personnes. */
    private fun fillSlots(options: List<List<MealOption>>): List<MealOption>? {
        var likings = DoubleArray(slotCount + 1)
        val picks = options.map { list ->
            val step = PersonStep(list.map { it.slots() }.toIntArray(), list.map { it.liking }.toDoubleArray())
            val picked = IntArray(slotCount + 1)
            likings = step.extend(likings, picked)
            picked
        }
        val best = likings.last()
        if (best == Double.NEGATIVE_INFINITY) return null
        // La plus petite dépense qui donne ce résultat.
        var left = likings.indexOfFirst { it >= best - TasteSettings.SAME }
        return options.indices.reversed().map { person ->
            options[person][picks[person][left]].also { left -= it.slots() }
        }.reversed()
    }

    private fun MealOption.slots(): Int = price.toSlots(slot).toInt()
}

private fun List<MealOption>.groupLiking(): Double = map { it.liking }.toGroupLiking()

/** Ajoute une personne au calcul. [slots] monte avec [likings] : ses plats sont rangés du moins cher au plus cher. */
private class PersonStep(private val slots: IntArray, private val likings: DoubleArray) {
    /** Note dans [picked] le plat choisi pour chaque dépense. */
    fun extend(before: DoubleArray, picked: IntArray): DoubleArray = DoubleArray(before.size) { spent ->
        var best = Double.NEGATIVE_INFINITY
        var option = 0
        while (option < slots.size && slots[option] <= spent) {
            val liking = before[spent - slots[option]] + likings[option]
            if (liking > best + TasteSettings.SAME) {
                best = liking
                picked[spent] = option
            }
            option++
        }
        best
    }
}

/** Les plats que nul autre ne bat à la fois en prix et en envie, du moins cher au plus cher. */
private fun List<MealOption>.keepUnbeaten(): List<MealOption> {
    val kept = mutableListOf<MealOption>()
    sortedWith(compareBy<MealOption> { it.price }.thenByDescending { it.liking }).forEach { option ->
        if (kept.isEmpty() || option.liking > kept.last().liking + TasteSettings.SAME) kept += option
    }
    return kept
}

/** La plus grande tranche qui tombe juste sur tous les prix, sans devenir trop fine pour un vieux téléphone. */
private fun List<MealOption>.findSlot(budget: Long): Long {
    val shared = fold(0L) { divisor, option -> greatestDivisor(option.price, divisor) }
    return maxOf(shared, TasteSettings.SMALLEST_SLOT, budget.toSlots(TasteSettings.MOST_SLOTS))
}

/** Arrondi au-dessus : le vrai total ne dépasse jamais le budget. */
private fun Long.toSlots(slot: Long): Long = this / slot + if (this % slot > 0) 1 else 0

private tailrec fun greatestDivisor(left: Long, right: Long): Long =
    if (right == 0L) left else greatestDivisor(right, left % right)

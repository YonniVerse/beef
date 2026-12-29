package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishCategory

private val MainCategories = setOf(DishCategory.PIZZA, DishCategory.MAIN)

/**
 * Ce qu'une personne peut prendre comme repas. Une entrée ou un dessert ne sert de repas que si aucun plat ne lui
 * convient, ou si la carte n'en a pas.
 */
internal fun DishJudge.findOptions(card: List<ReadDish>, person: PersonTaste): List<MealOption> {
    val possible = card.mapNotNull { read -> judge(read, person)?.let { read.dish to it } }
    return possible.filter { (dish, _) -> dish.category in MainCategories }.ifEmpty { possible }
        .flatMap { (dish, appeal) -> dish.toOptions(appeal) }
}

private fun Dish.toOptions(appeal: DishAppeal): List<MealOption> {
    val pricedSizes = sizes.filter { it.price != null }.sortedBy { it.price }
    val priced = pricedSizes.mapIndexed { index, size ->
        val bonus = TasteSettings.LARGEST_SIZE_BONUS * index / pricedSizes.size
        MealOption(this, size, appeal, appeal.liking + bonus)
    }
    return priced + (sizes - pricedSizes.toSet()).map { MealOption(this, it, appeal, appeal.liking) }
}

/** Les prix connus d'abord ; les inconnus ne servent que s'ils ne suffisent pas. */
internal fun List<List<MealOption>>.planUnder(budget: Budget?): List<MealOption>? {
    if (budget == null) return GroupPlanner(this, Long.MAX_VALUE).plan()
    val total = budget.totalFor(size)
    val allowed = map { options -> options.filter { !budget.isPerPerson || it.price <= budget.ariary } }
    val priced = allowed.map { options -> options.filter { it.size.price != null } }
    val weighed = allowed.map { options -> options.map { it.weighPrice() } }
    return GroupPlanner(priced, total).plan() ?: GroupPlanner(weighed, total).plan()
}

/** Un prix inconnu compte pour zéro : sans ce malus, il passerait devant un plat aussi tentant au prix connu. */
private fun MealOption.weighPrice(): MealOption =
    if (size.price != null) this else MealOption(dish, size, appeal, liking - TasteSettings.UNKNOWN_PRICE_COST)

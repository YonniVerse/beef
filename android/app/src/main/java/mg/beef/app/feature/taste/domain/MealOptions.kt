package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.menu.domain.DishSize

private val MainCategories = setOf(DishCategory.PIZZA, DishCategory.MAIN)

/** Un plat possible pour une personne, dans une taille. Un prix inconnu compte pour zéro : total « au moins ». */
internal class MealOption(val dish: Dish, val size: DishSize, val appeal: DishAppeal, override val liking: Double) :
    PlanChoice {
    override val price: Long = size.price ?: 0
}

/**
 * Ce qu'une personne peut prendre comme repas. Une entrée ou un dessert ne sert de repas que si aucun plat ne lui
 * convient, ou si la carte n'en a pas.
 */
internal fun DishJudge.findOptions(card: List<ReadDish>, person: PersonTaste): List<MealOption> {
    val possible = card.mapNotNull { read -> judge(read, person)?.let { read.dish to it } }
    return possible.filter { (dish, _) -> dish.category in MainCategories }.ifEmpty { possible }
        .flatMap { (dish, appeal) ->
            dish.sizeBonuses().map { (size, bonus) -> MealOption(dish, size, appeal, appeal.liking + bonus) }
        }
}

/** Les prix connus du moins cher au plus cher, avec un petit plus pour les grandes tailles, puis les inconnus. */
internal fun Dish.sizeBonuses(): List<Pair<DishSize, Double>> {
    val pricedSizes = sizes.filter { it.price != null }.sortedBy { it.price }
    return pricedSizes.mapIndexed { index, size ->
        size to TasteSettings.LARGEST_SIZE_BONUS * index / pricedSizes.size
    } + (sizes - pricedSizes.toSet()).map { it to 0.0 }
}

/** Un prix inconnu compte pour zéro : sans ce malus, il passerait devant un plat aussi tentant au prix connu. */
internal fun MealOption.weighPrice(): MealOption =
    if (size.price != null) this else MealOption(dish, size, appeal, liking - TasteSettings.UNKNOWN_PRICE_COST)

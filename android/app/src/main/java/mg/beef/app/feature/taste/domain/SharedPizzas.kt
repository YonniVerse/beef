package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.menu.domain.DishSize

internal const val PIZZA_EATERS = 2
private const val TABLE_SIZE = 3

/** Une pizza vue par tout le groupe. [appeals] suit l'ordre des personnes, vide pour qui n'en mange pas. */
internal class PizzaOption(
    val dish: Dish,
    val size: DishSize,
    val appeals: List<DishAppeal?>,
    private val bonus: Double
) {
    val price: Long = size.price ?: 0

    /** Moins l'infini : un avis qu'aucun autre ne rattrape. */
    val likings: DoubleArray =
        DoubleArray(appeals.size) { person -> appeals[person]?.let { it.liking + bonus } ?: Double.NEGATIVE_INFINITY }

    fun weighPrice(): PizzaOption =
        if (size.price != null) this else PizzaOption(dish, size, appeals, bonus - TasteSettings.UNKNOWN_PRICE_COST)
}

internal fun DishJudge.findPizzas(card: List<ReadDish>, people: List<PersonTaste>): List<PizzaOption> =
    card.filter { it.dish.category == DishCategory.PIZZA }.flatMap { read ->
        val appeals = people.map { judge(read, it) }
        read.dish.sizeBonuses().map { (size, bonus) -> PizzaOption(read.dish, size, appeals, bonus) }
    }

/** Deux tiers de pizza par personne, arrondis au-dessus. */
internal fun countPizzas(personCount: Int): Int = (PIZZA_EATERS * personCount + TABLE_SIZE - 1) / TABLE_SIZE

/**
 * Des tablées de trois, qui font juste deux pizzas. S'il en reste un, la dernière est de quatre : personne ne mange
 * seul. Le total des pizzas reste celui de [countPizzas] pour tout le groupe.
 */
internal fun <T> List<T>.toTables(): List<List<T>> = if (size > TABLE_SIZE && size % TABLE_SIZE == 1) {
    dropLast(TABLE_SIZE + 1).chunked(TABLE_SIZE) + listOf(takeLast(TABLE_SIZE + 1))
} else {
    chunked(TABLE_SIZE)
}

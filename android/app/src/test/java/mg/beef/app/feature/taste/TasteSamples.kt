package mg.beef.app.feature.taste

import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.menu.domain.DishSize
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.taste.domain.EatenDish
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory

internal const val DAY = 86_400_000L
internal const val NOW = 1_000 * DAY

internal const val ANA = "ana"
internal const val BEN = "ben"
internal const val CLEO = "cleo"
internal val Friends = listOf(ANA, BEN, CLEO)

internal val Center = GeoPoint(49.29, -12.27)

internal fun dish(
    name: String,
    price: Long? = 20_000,
    category: DishCategory = DishCategory.MAIN,
    ingredients: String = "Tomate"
) = Dish(name, name, category, sizes = listOf(DishSize(price = price)), ingredients = ingredients)

internal fun pizza(name: String, price: Long? = 20_000, ingredients: String = "Tomate") =
    dish(name, price, DishCategory.PIZZA, ingredients)

internal fun place(id: String, vararg dishes: Dish) =
    Place(id, id, PlaceType.RESTAURANT, Center, dishes = dishes.toList())

internal fun Dish.eatenBy(personId: String, taste: Int?, daysAgo: Int = 60) =
    EatenDish(personId, this, placeId = "ailleurs", eatenAt = NOW - daysAgo * DAY, taste = taste)

internal fun answers(vararg given: Triple<String, TasteFamily, TasteAnswer>) =
    TasteMemory(given.groupBy({ it.first }, { it.second to it.third }).mapValues { it.value.toMap() })

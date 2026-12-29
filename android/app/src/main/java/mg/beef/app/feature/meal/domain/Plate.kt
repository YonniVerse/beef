package mg.beef.app.feature.meal.domain

/** Une assiette posée sur la table, et tous ceux qui en mangent. */
data class Plate(val dish: MealDish, val eaters: List<MealPerson>)

/** Un plat partagé n'y est qu'une fois ; le même plat pris par chacun y est autant de fois. Les miennes d'abord. */
fun Meal.plates(): List<Plate> {
    val selfFirst = people.sortedByDescending { it.id == selfId }
    return selfFirst.flatMap { person ->
        person.dishes.map { dish -> Plate(dish, selfFirst.filter { it.id == person.id || it.id in dish.sharedWith }) }
    }.distinctBy { plate -> plate.dish.id to plate.eaters.map { it.id } }
}

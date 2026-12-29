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

/**
 * Remplace les plats de [eaterId], comme le serveur le fera à la réception : le plat arrive chez ceux qui le partagent,
 * sauf dans une part confirmée, et repart de chez qui ne le partage plus.
 */
fun List<MealPerson>.fillPlates(eaterId: String, dishes: List<MealDish>, senderId: String): List<MealPerson> {
    val wanted = dishes.associate { it.id to companionsOf(eaterId, it) }
    val cleared = map { person ->
        if (person.id == eaterId) {
            val own = dishes.map { it.copy(sharedWith = emptyList()) }
            person.copy(filledById = senderId.takeIf { own.isNotEmpty() }, dishes = own)
        } else {
            person.leavePlates(eaterId, wanted, senderId)
        }
    }
    return dishes.fold(cleared) { people, dish -> people.sharePlate(eaterId, dish, wanted.getValue(dish.id), senderId) }
}

/** Qui quitte le repas quitte aussi les assiettes partagées. */
fun List<MealPerson>.without(personId: String): List<MealPerson> = filter { it.id != personId }.map { person ->
    person.copy(dishes = person.dishes.map { it.copy(sharedWith = it.sharedWith - personId) })
}

/** Rejoindre une assiette, c'est la partager avec tous ceux qui en mangent déjà. */
private fun List<MealPerson>.companionsOf(eaterId: String, dish: MealDish): Set<String> {
    val chosen = filter { it.id in dish.sharedWith }
    val others = chosen.map { it.plate(dish.id)?.sharedWith.orEmpty() }.filter { eaterId !in it }.flatten()
    return (chosen.map { it.id } + others).toSet() - eaterId
}

private fun MealPerson.leavePlates(eaterId: String, wanted: Map<String, Set<String>>, senderId: String): MealPerson {
    val isLent = filledById == senderId && id != senderId
    val kept = dishes.mapNotNull { dish ->
        val isReleased = wanted[dish.id]?.contains(id) == false
        if (eaterId in dish.sharedWith && isReleased && isLent) {
            null
        } else {
            dish.copy(sharedWith = dish.sharedWith - eaterId)
        }
    }
    return copy(filledById = filledById.takeIf { kept.isNotEmpty() }, dishes = kept)
}

private fun List<MealPerson>.sharePlate(eaterId: String, dish: MealDish, wanted: Set<String>, senderId: String) =
    filter { it.id == eaterId || (it.id in wanted && it.accepts(dish)) }.map { it.id }.let { group ->
        map { person ->
            if (person.id in group) {
                person.withPlate(dish.copy(sharedWith = group - person.id), senderId)
            } else {
                person.copy(dishes = person.dishes.map { if (it.id == dish.id) it.leaving(group) else it })
            }
        }
    }

private fun MealPerson.plate(dishId: String): MealDish? = dishes.find { it.id == dishId }

private fun MealPerson.eats(dish: MealDish): Boolean = plate(dish.id)?.let { it.sizeLabel == dish.sizeLabel } == true

private fun MealPerson.accepts(dish: MealDish): Boolean = eats(dish) || filledById != id

private fun MealPerson.withPlate(dish: MealDish, senderId: String): MealPerson =
    if (eats(dish)) {
        copy(dishes = dishes.map { if (it.id == dish.id) it.copy(sharedWith = dish.sharedWith) else it })
    } else {
        copy(filledById = senderId, dishes = dishes.filter { it.id != dish.id } + dish)
    }

private fun MealDish.leaving(group: List<String>) = copy(sharedWith = sharedWith - group.toSet())

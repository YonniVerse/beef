package mg.beef.app.feature.meal.domain

/** [score] manque pour qui n'a pas noté ce plat. */
data class PersonScore(val userId: String, val name: String, val score: Int?)

data class DishScores(val dish: MealDish, val scores: List<PersonScore>)

data class CriterionScores(val criterion: Criterion, val scores: List<PersonScore>)

data class PersonComment(val userId: String, val name: String, val text: String)

/** Chaque plat mangé, une seule fois même en plusieurs tailles, avec la note de ceux qui l'ont pris. */
fun Meal.scoresByDish(): List<DishScores> = people.flatMap { it.dishes }.distinctBy { it.id }.map { dish ->
    val eaters = people.filter { person -> person.dishes.any { it.id == dish.id } }
    DishScores(dish, eaters.map { PersonScore(it.id, it.name, ratingOf(it)?.tastes?.get(dish.id)) })
}

/** Qui n'a rien noté n'y est pas : la ligne de son plat le dit déjà. */
fun Meal.scoresByCriterion(): List<CriterionScores> = mode.criteria.map { criterion ->
    CriterionScores(
        criterion,
        people.mapNotNull { person ->
            ratingOf(person)?.let { PersonScore(person.id, person.name, it.scores[criterion]) }
        }
    )
}

fun Meal.comments(): List<PersonComment> = people.mapNotNull { person ->
    ratingOf(person)?.comment?.takeIf { it.isNotEmpty() }?.let { PersonComment(person.id, person.name, it) }
}

private fun Meal.ratingOf(person: MealPerson): MealRating? = ratings.find { it.userId == person.id }

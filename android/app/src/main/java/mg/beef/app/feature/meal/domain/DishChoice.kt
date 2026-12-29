package mg.beef.app.feature.meal.domain

import kotlinx.serialization.Serializable

/** Plat choisi par une personne, dans la taille qu'elle a prise. [sharedWith] en mangent dans la même assiette. */
@Serializable
data class DishChoice(val dishId: String, val sizeLabel: String? = null, val sharedWith: List<String> = emptyList())

fun List<DishChoice>.toggle(choice: DishChoice): List<DishChoice> =
    if (any { it.dishId == choice.dishId }) filter { it.dishId != choice.dishId } else this + choice

fun List<DishChoice>.withSize(dishId: String, label: String?): List<DishChoice> =
    map { if (it.dishId == dishId) it.copy(sizeLabel = label) else it }

/** Partage le plat avec cette personne, ou le lui reprend. */
fun List<DishChoice>.toggleCompanion(dishId: String, personId: String): List<DishChoice> = map { choice ->
    when {
        choice.dishId != dishId -> choice
        personId in choice.sharedWith -> choice.copy(sharedWith = choice.sharedWith - personId)
        else -> choice.copy(sharedWith = choice.sharedWith + personId)
    }
}

/** Une personne partie ne partage plus rien. */
fun List<DishChoice>.without(personId: String): List<DishChoice> =
    map { it.copy(sharedWith = it.sharedWith - personId) }

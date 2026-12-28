package mg.beef.app.feature.meal.domain

import kotlinx.serialization.Serializable

/** Plat choisi par une personne, dans la taille qu'elle a prise. */
@Serializable
data class DishChoice(val dishId: String, val sizeLabel: String? = null)

fun List<DishChoice>.toggle(choice: DishChoice): List<DishChoice> =
    if (any { it.dishId == choice.dishId }) filter { it.dishId != choice.dishId } else this + choice

fun List<DishChoice>.withSize(dishId: String, label: String?): List<DishChoice> =
    map { if (it.dishId == dishId) it.copy(sizeLabel = label) else it }

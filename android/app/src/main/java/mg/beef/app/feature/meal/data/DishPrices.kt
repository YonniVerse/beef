package mg.beef.app.feature.meal.data

import mg.beef.app.core.data.api.DishChoicePayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.feature.meal.domain.DishChoice

/** Ajoute le prix de la carte, tel que la personne le voit : il peut changer avant l'envoi. */
suspend fun BeefDatabase.priced(dishes: List<DishChoice>): List<DishChoicePayload> = dishes.map { choice ->
    val price = menu().dish(choice.dishId)?.sizes?.find { it.label == choice.sizeLabel }?.price
    DishChoicePayload(choice.dishId, choice.sizeLabel, price, choice.sharedWith.ifEmpty { null })
}

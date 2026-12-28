package mg.beef.app.feature.album.domain

/** Ce qui manque encore avant d'ajouter des photos à un repas. */
sealed interface AddingStep {
    data class ChooseMeal(val meals: List<MealPhotos>) : AddingStep

    /** Trop de photos pour [meal] : la personne garde celles qu'elle veut. */
    data class KeepSome(val meal: MealPhotos) : AddingStep

    data class Ready(val mealId: String) : AddingStep

    /** Plus aucun repas ne peut recevoir de photo. */
    data object NoRoom : AddingStep
}

/** [mealId] : le repas déjà choisi. Rempli entre-temps, il n'est jamais remplacé sans demander. */
fun List<MealPhotos>.stepFor(photoCount: Int, mealId: String?): AddingStep {
    val open = filter { it.photoRoom > 0 }
    val chosen = if (mealId == null) open.singleOrNull() else open.find { it.mealId == mealId }
    return when {
        open.isEmpty() -> AddingStep.NoRoom
        chosen == null -> AddingStep.ChooseMeal(open)
        photoCount > chosen.photoRoom -> AddingStep.KeepSome(chosen)
        else -> AddingStep.Ready(chosen.mealId)
    }
}

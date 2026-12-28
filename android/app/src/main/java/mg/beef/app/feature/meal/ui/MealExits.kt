package mg.beef.app.feature.meal.ui

/** Sorties de la page d'un repas. */
class MealExits(val onClose: () -> Unit, val onOpenPlace: (String) -> Unit, val onAddDish: (placeId: String) -> Unit)

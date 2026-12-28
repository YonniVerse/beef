package mg.beef.app.feature.outing.ui

/** Pages ouvertes depuis le calendrier. */
class OutingsExits(val onOpenCrew: () -> Unit, val onOpenMeal: (String) -> Unit, val onOpenOuting: (String) -> Unit)

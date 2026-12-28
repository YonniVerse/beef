package mg.beef.app.feature.outing.ui

/** Pages ouvertes depuis l'onglet des sorties. */
class OutingsExits(
    val onOpenCrew: () -> Unit,
    val onOpenNotifications: () -> Unit,
    val onOpenMeal: (String) -> Unit,
    val onOpenOuting: (String) -> Unit
)

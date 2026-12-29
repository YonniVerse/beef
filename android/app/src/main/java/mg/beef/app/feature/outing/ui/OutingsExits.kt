package mg.beef.app.feature.outing.ui

/** Pages ouvertes depuis l'onglet des sorties. [onPlan] laisse proposer une sortie, ou dit pourquoi c'est fermé. */
class OutingsExits(
    val onOpenCrew: () -> Unit,
    val onOpenNotifications: () -> Unit,
    val onOpenMeal: (String) -> Unit,
    val onOpenOuting: (String) -> Unit,
    val onPlan: (open: () -> Unit) -> Unit,
    val onProposed: () -> Unit
)

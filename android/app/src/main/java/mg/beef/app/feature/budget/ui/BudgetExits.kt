package mg.beef.app.feature.budget.ui

/** Ce qui mène hors de la page du budget. */
class BudgetExits(val onClose: () -> Unit, val onOpenPlace: (String) -> Unit, val onTellTastes: () -> Unit)

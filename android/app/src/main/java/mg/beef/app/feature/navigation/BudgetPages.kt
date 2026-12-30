package mg.beef.app.feature.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import mg.beef.app.feature.budget.ui.BudgetExits
import mg.beef.app.feature.budget.ui.BudgetPage
import mg.beef.app.feature.budget.ui.BudgetViewModel
import mg.beef.app.feature.choose.ui.ChooseViewModel

/** Trouver où manger avec une somme donnée. */
fun EntryProviderScope<NavKey>.budgetEntries(
    pages: MutableList<NavKey>,
    latest: () -> PageContext,
    choose: ChooseViewModel
) {
    entry<BudgetKey> { key ->
        val chosen by choose.uiState.collectAsStateWithLifecycle()
        val exits = BudgetExits(
            onClose = { pages.closePage(key) },
            onOpenPlace = { pages.add(PlaceKey(it)) },
            onTellTastes = { pages.add(TasteGameKey) }
        )
        val budget: BudgetViewModel = viewModel(factory = BudgetViewModel.Factory)
        BudgetPage(latest().places, latest().crew, chosen.point, budget, exits)
    }
}

package mg.beef.app.feature.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import mg.beef.app.feature.choose.ui.ChooseViewModel

/** Trouver où manger avec une somme donnée. */
@Suppress("UNUSED_PARAMETER")
fun EntryProviderScope<NavKey>.budgetEntries(
    pages: MutableList<NavKey>,
    latest: () -> PageContext,
    choose: ChooseViewModel
) = Unit

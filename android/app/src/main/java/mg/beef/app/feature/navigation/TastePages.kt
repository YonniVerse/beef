package mg.beef.app.feature.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/** Mes goûts : le jeu et la page du profil. */
@Suppress("UNUSED_PARAMETER")
fun EntryProviderScope<NavKey>.tasteEntries(pages: MutableList<NavKey>, latest: () -> PageContext) = Unit

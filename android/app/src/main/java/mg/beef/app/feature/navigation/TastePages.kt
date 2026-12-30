package mg.beef.app.feature.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import mg.beef.app.feature.taste.ui.TasteGamePage
import mg.beef.app.feature.taste.ui.TastesPage
import mg.beef.app.feature.taste.ui.TastesViewModel

/** Mes goûts : le jeu et la page du profil. */
fun EntryProviderScope<NavKey>.tasteEntries(pages: MutableList<NavKey>, latest: () -> PageContext) {
    entry<TasteGameKey> { key ->
        val viewModel = tastesViewModel(latest())
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        TasteGamePage(uiState, viewModel::answer, onClose = { pages.closePage(key) })
    }
    entry<TastesKey> { key ->
        val viewModel = tastesViewModel(latest())
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        TastesPage(
            uiState = uiState,
            onAnswer = viewModel::answer,
            onPlay = { pages.add(TasteGameKey) },
            onClose = { pages.closePage(key) }
        )
    }
}

@Composable
private fun tastesViewModel(context: PageContext): TastesViewModel =
    viewModel(factory = TastesViewModel.factory(context.crew.selfId))

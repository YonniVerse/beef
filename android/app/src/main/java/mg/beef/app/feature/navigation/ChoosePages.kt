package mg.beef.app.feature.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import mg.beef.app.feature.choose.ui.AroundPage
import mg.beef.app.feature.choose.ui.ChooseViewModel
import mg.beef.app.feature.choose.ui.DrawExits
import mg.beef.app.feature.choose.ui.DrawPage
import mg.beef.app.feature.choose.ui.SearchExits
import mg.beef.app.feature.choose.ui.SearchPage
import mg.beef.app.feature.outing.ui.ProposeOutingSheet

/** Pages de « Choisir où manger ». */
fun EntryProviderScope<NavKey>.chooseEntries(
    pages: NavBackStack<NavKey>,
    context: () -> PageContext,
    viewModel: ChooseViewModel
) {
    val openPlace: (String) -> Unit = { pages.add(PlaceKey(it)) }
    entry<SearchKey> { key ->
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val exits = SearchExits(
            onClose = { pages.closePage(key) },
            onOpenPlace = openPlace,
            onAround = { pages.add(AroundKey()) },
            onDraw = { pages.add(DrawKey) },
            onAddPlace = { name ->
                pages.closePage(key)
                context().placeLinks.onAdd(name)
            }
        )
        SearchPage(context().places, context().crew, viewModel, uiState, exits)
    }
    entry<AroundKey> { key ->
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        AroundPage(context().places, viewModel, uiState, key.startsPicking, { pages.closePage(key) }, openPlace)
    }
    entry<DrawKey> { key ->
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        var proposedPlaceId by rememberSaveable { mutableStateOf<String?>(null) }
        val exits = DrawExits(
            onClose = { pages.closePage(key) },
            onOpenPlace = openPlace,
            onPickPoint = { pages.add(AroundKey(startsPicking = true)) },
            onProposeOuting = { id -> context().gate.through { proposedPlaceId = id } }
        )
        DrawPage(context().places, context().crew, viewModel, uiState, exits)
        proposedPlaceId?.let { ProposeOutingSheet(it, context().places, onClose = { proposedPlaceId = null }) }
    }
}

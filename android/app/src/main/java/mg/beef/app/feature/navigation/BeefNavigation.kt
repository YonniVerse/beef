package mg.beef.app.feature.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable
import mg.beef.app.R
import mg.beef.app.feature.addplace.ui.AddPlaceSheet
import mg.beef.app.feature.map.ui.MapActions
import mg.beef.app.feature.map.ui.MapScreen
import mg.beef.app.feature.outing.ui.EmptyOutingsScreen
import mg.beef.app.feature.outing.ui.OutingsScreen
import mg.beef.app.feature.outing.ui.OutingsViewModel
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.ui.PlaceOverlay
import mg.beef.app.feature.place.ui.PlacesViewModel
import mg.beef.app.feature.place.ui.RefusalDialog
import mg.beef.app.feature.place.ui.rememberPlaceOpening
import mg.beef.app.feature.session.domain.Crew

@Serializable
data object MapKey : NavKey

@Serializable
data object OutingsKey : NavKey

enum class Destination(val key: NavKey, @get:StringRes val label: Int) {
    MAP(MapKey, R.string.tab_map),
    OUTINGS(OutingsKey, R.string.tab_outings)
}

/** La carte reste toujours au fond de la pile : retour y ramène, puis quitte l'application. */
fun MutableList<NavKey>.switchTo(destination: NavKey) {
    if (last() == destination) return
    while (size > 1) removeAt(lastIndex)
    if (destination != MapKey) add(destination)
}

/** Les deux onglets, et au-dessus d'eux le lieu ouvert et l'ajout d'un lieu. */
@Composable
fun BeefNavigation(crew: Crew, modifier: Modifier = Modifier) {
    val viewModel: PlacesViewModel = viewModel(factory = PlacesViewModel.Factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(MapKey)
    val opening = rememberPlaceOpening()
    var isAdding by rememberSaveable { mutableStateOf(false) }
    val openPlace = { id: String, from: Rect? -> opening.open(id, from) }
    val dock: @Composable (Boolean) -> Unit = { isOnTint ->
        BeefDock(
            current = backStack.last(),
            onSelect = { backStack.switchTo(it) },
            onRateMeal = { uiState.selected?.let { openPlace(it.id, null) } },
            isOnTint = isOnTint
        )
    }
    val openedPlace = uiState.places.find { it.id == opening.placeId }

    Box(modifier.fillMaxSize()) {
        Tabs(
            backStack = backStack,
            mapScreen = {
                val actions = mapActions(viewModel, openPlace, onAdd = { isAdding = true })
                MapScreen(crew, uiState, actions, dock = { dock(false) })
            },
            outingsScreen = { OutingsTab(crew, openPlace, { backStack.switchTo(MapKey) }, dock) },
            // Sous un lieu ouvert, TalkBack ne doit lire que le lieu.
            modifier = if (opening.isOpen) Modifier.clearAndSetSemantics { } else Modifier
        )
        openedPlace?.let { PlaceOverlay(opening, it) }
    }
    uiState.refusal?.let { RefusalDialog(it, onDismiss = { viewModel.dismissRefusal(it.id) }) }
    if (isAdding) {
        val start = uiState.selected?.position ?: CityArea.center
        AddPlaceSheet(start, onDismiss = { isAdding = false }, onAdded = {
            isAdding = false
            viewModel.focus(it)
        })
    }
}

private fun mapActions(viewModel: PlacesViewModel, openPlace: (String, Rect?) -> Unit, onAdd: () -> Unit) = MapActions(
    onSelect = viewModel::select,
    onFocus = viewModel::focus,
    onFocused = viewModel::onFocused,
    onOpen = { place, from -> openPlace(place.id, from) },
    onAdd = onAdd
)

@Composable
private fun Tabs(
    backStack: NavBackStack<NavKey>,
    mapScreen: @Composable () -> Unit,
    outingsScreen: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        // On change souvent d'onglet : rien ne bouge, sauf l'aperçu du retour qui suit le doigt.
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        entryProvider = entryProvider {
            entry<MapKey> { mapScreen() }
            entry<OutingsKey> { outingsScreen() }
        },
        modifier = modifier
    )
}

@Composable
private fun OutingsTab(
    crew: Crew,
    onOpenPlace: (String, Rect?) -> Unit,
    onOpenMap: () -> Unit,
    dock: @Composable (Boolean) -> Unit
) {
    val viewModel: OutingsViewModel = viewModel(factory = OutingsViewModel.Factory)
    val outings = viewModel.outings.collectAsStateWithLifecycle().value ?: return
    if (outings.isEmpty()) {
        EmptyOutingsScreen(onOpenMap, dock = { dock(false) })
    } else {
        OutingsScreen(outings, crew, onOpenPlace, dock = { dock(true) })
    }
}

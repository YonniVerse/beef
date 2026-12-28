package mg.beef.app.feature.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import mg.beef.app.feature.album.ui.AlbumViewModel
import mg.beef.app.feature.choose.ui.ChooseViewModel
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.map.ui.MapActions
import mg.beef.app.feature.map.ui.MapScreen
import mg.beef.app.feature.map.ui.TopActions
import mg.beef.app.feature.order.ui.OrderStrip
import mg.beef.app.feature.outing.ui.OutingsExits
import mg.beef.app.feature.outing.ui.OutingsScreen
import mg.beef.app.feature.outing.ui.OutingsViewModel
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.PlaceActions
import mg.beef.app.feature.place.ui.PlaceOpening
import mg.beef.app.feature.place.ui.PlaceOverlay
import mg.beef.app.feature.place.ui.PlacesUiState
import mg.beef.app.feature.place.ui.PlacesViewModel
import mg.beef.app.feature.place.ui.RefusalDialog
import mg.beef.app.feature.place.ui.rememberPlaceOpening
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.SessionUiState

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

/** Les deux onglets, au-dessus d'eux le lieu ouvert et l'ajout d'un lieu, puis les pages. */
@Composable
fun BeefNavigation(crew: Crew, session: SessionUiState, crewActions: CrewActions, modifier: Modifier = Modifier) {
    val viewModel: PlacesViewModel = viewModel(factory = PlacesViewModel.Factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val opening = rememberPlaceOpening()
    val pages = rememberNavBackStack(NoPageKey)
    val hasPage = pages.size > 1
    val choose: ChooseViewModel = viewModel(factory = ChooseViewModel.Factory)
    val orderLinks = rememberOrderLinks(pages)
    // Nom du lieu à ajouter, vide si on part de la carte. Nul : le panneau est fermé.
    var addedName by rememberSaveable { mutableStateOf<String?>(null) }
    ForgetPositionWhenDone(pages, choose)
    val tabs = rememberNavBackStack(MapKey)

    Box(modifier.fillMaxSize()) {
        Box(if (hasPage) Modifier.clearAndSetSemantics { } else Modifier) {
            Home(crew, viewModel, uiState, opening, pages, tabs, orderLinks, onAdd = { addedName = "" })
        }
        Pages(
            pages = pages,
            context = PageContext(
                crew = crew,
                session = session,
                crewActions = crewActions,
                places = uiState.places,
                placeLinks = PlaceLinks(
                    onOpen = { opening.open(it, null) },
                    onFavorite = viewModel::toggleFavorite,
                    onAdd = { addedName = it },
                    onCorrect = viewModel::correct,
                    hiddenPlaces = uiState.hiddenPlaces
                ),
                orderLinks = orderLinks
            ),
            choose = choose
        )
    }
    addedName?.let { AddPlace(it, uiState, viewModel, onClose = { addedName = null }) }
    // Un refus reçu pendant une saisie attend qu'elle soit finie.
    if (!hasPage) uiState.refusal?.let { RefusalDialog(it, onDismiss = { viewModel.dismissRefusal(it.id) }) }
}

@Composable
private fun AddPlace(name: String, uiState: PlacesUiState, viewModel: PlacesViewModel, onClose: () -> Unit) =
    AddPlaceSheet(uiState.selected?.position ?: CityArea.center, name, onDismiss = onClose, onAdded = {
        onClose()
        viewModel.focus(it)
    })

/** La position ne sert qu'aux pages de choix. */
@Composable
private fun ForgetPositionWhenDone(pages: List<NavKey>, choose: ChooseViewModel) {
    val isChoosing = pages.any { it is ChooseKey }
    LaunchedEffect(isChoosing) { if (!isChoosing) choose.forget() }
}

@Composable
private fun Home(
    crew: Crew,
    viewModel: PlacesViewModel,
    uiState: PlacesUiState,
    opening: PlaceOpening,
    pages: MutableList<NavKey>,
    backStack: NavBackStack<NavKey>,
    orderLinks: OrderLinks,
    onAdd: () -> Unit
) {
    val dock: @Composable (Boolean) -> Unit = { isOnTint ->
        Column {
            OrderStrip(orderLinks.orders, orderLinks::openStrip, isOnTint = isOnTint)
            BeefDock(
                current = backStack.last(),
                onSelect = { backStack.switchTo(it) },
                onRateMeal = { pages.add(RecordMealKey(uiState.selected?.id, isChosen = false)) },
                isOnTint = isOnTint
            )
        }
    }
    Tabs(
        backStack = backStack,
        mapScreen = {
            val actions = mapActions(viewModel, opening, pages, onAdd)
            MapScreen(crew, uiState, rememberUnreadCount(), actions, dock = { dock(false) })
        },
        outingsScreen = {
            OutingsTab(crew, uiState.places + uiState.hiddenPlaces, pages, dock = { dock(false) })
        },
        // Sous un lieu ouvert, TalkBack ne doit lire que le lieu.
        modifier = if (opening.isOpen) Modifier.clearAndSetSemantics { } else Modifier
    )
    uiState.find(opening.placeId)?.let { place ->
        val actions = PlaceActions(
            onClose = opening::close,
            onRecordMeal = { pages.add(RecordMealKey(place.id, isChosen = true)) },
            edits = pages.editsOf(place.id),
            onFavorite = { viewModel.toggleFavorite(place) },
            onStartOrder = { mode -> orderLinks.start(place.id, mode) },
            onOpenOrder = { orderLinks.at(place.id)?.let(orderLinks::open) }
        )
        val hasOrder = orderLinks.at(place.id) != null
        PlaceOverlay(opening, place, crew, hasOrder, actions, isOnTop = pages.size == 1)
    }
}

private fun mapActions(
    viewModel: PlacesViewModel,
    opening: PlaceOpening,
    pages: MutableList<NavKey>,
    onAdd: () -> Unit
) = MapActions(
    onSelect = viewModel::select,
    onFocus = viewModel::focus,
    onFocused = viewModel::onFocused,
    onOpen = { place, from -> opening.open(place.id, from) },
    onFavorite = viewModel::toggleFavorite,
    top = TopActions(
        onOpenCrew = { pages.add(CrewKey) },
        onOpenNotifications = { pages.add(NotificationsKey) },
        onSearch = { pages.add(SearchKey) },
        onAdd = onAdd
    )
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
private fun OutingsTab(crew: Crew, places: List<Place>, pages: MutableList<NavKey>, dock: @Composable () -> Unit) {
    val exits = OutingsExits(
        onOpenCrew = { pages.add(CrewKey) },
        onOpenNotifications = { pages.add(NotificationsKey) },
        onOpenMeal = { pages.add(MealKey(it)) },
        onOpenOuting = { pages.add(OutingKey(it)) }
    )
    OutingsScreen(
        crew = crew,
        unreadCount = rememberUnreadCount(),
        places = places,
        viewModel = viewModel(factory = OutingsViewModel.Factory),
        album = viewModel(factory = AlbumViewModel.Factory),
        exits = exits,
        isOnTop = pages.size == 1,
        dock = dock
    )
}

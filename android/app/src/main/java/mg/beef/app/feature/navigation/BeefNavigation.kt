package mg.beef.app.feature.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import mg.beef.app.feature.album.ui.AlbumViewModel
import mg.beef.app.feature.choose.ui.ChooseViewModel
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.WaitingStrip
import mg.beef.app.feature.map.ui.LocationActions
import mg.beef.app.feature.map.ui.MapActions
import mg.beef.app.feature.map.ui.MapContent
import mg.beef.app.feature.map.ui.MapScreen
import mg.beef.app.feature.map.ui.PlacesPanelActions
import mg.beef.app.feature.map.ui.TopActions
import mg.beef.app.feature.notification.ui.AlertsViewModel
import mg.beef.app.feature.outing.ui.AlbumRequest
import mg.beef.app.feature.outing.ui.OutingsExits
import mg.beef.app.feature.outing.ui.OutingsScreen
import mg.beef.app.feature.outing.ui.OutingsViewModel
import mg.beef.app.feature.outing.ui.rememberAlbumRequest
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
import mg.beef.app.feature.update.ui.UpdateNewsNotice
import mg.beef.app.feature.update.ui.UpdateStrip
import mg.beef.app.feature.update.ui.UpdateViewModel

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
    val album = rememberAlbumRequest()
    val choose: ChooseViewModel = viewModel(factory = ChooseViewModel.Factory)
    val waiting = rememberWaiting(crew)
    val orderLinks = rememberOrderLinks(pages, waiting.gate)
    val adding = rememberPlaceAdding()
    val alerts: AlertsViewModel = viewModel(factory = AlertsViewModel.Factory)
    val update: UpdateViewModel = viewModel(factory = UpdateViewModel.Factory)
    ForgetPositionWhenDone(pages, choose)

    Box(modifier.fillMaxSize()) {
        Box(if (hasPage || waiting.uiState.hasArrival) Modifier.clearAndSetSemantics { } else Modifier) {
            Home(crew, viewModel, uiState, opening, pages, orderLinks, waiting, album, adding::open, alerts::offerOnce)
        }
        Pages(
            pages = pages,
            context = PageContext(
                crew = crew,
                account = PageAccount(session, crewActions, album::ask),
                places = uiState.places,
                placeLinks = placeLinks(viewModel, uiState, opening, adding),
                orderLinks = orderLinks,
                onUsefulAction = alerts::offerOnce
            ),
            choose = choose
        )
    }
    adding.Sheet(uiState, pages, onShow = viewModel::select)
    WaitingLayers(waiting, session, crewActions, canCelebrate = !hasPage && !adding.isOpen)
    val isFree = !hasPage && !adding.isOpen && !waiting.uiState.hasArrival && uiState.refusal == null
    // Une fenêtre à la fois : les nouveautés passent avant la question des notifications.
    val news = update.state.collectAsStateWithLifecycle().value.newsToShow
    if (isFree && news != null) UpdateNewsNotice(news, update::markNewsSeen)
    PhoneNotices(pages, alerts, canOffer = isFree && news == null)
    // Un refus reçu pendant une saisie attend qu'elle soit finie.
    if (!hasPage) uiState.refusal?.let { RefusalDialog(it, onDismiss = { viewModel.dismissRefusal(it.id) }) }
}

private fun Waiting.stripFor(crew: Crew): (@Composable () -> Unit)? =
    if (crew.isReady) null else ({ WaitingStrip(uiState.sign, viewModel::invite) })

private fun placeLinks(viewModel: PlacesViewModel, uiState: PlacesUiState, opening: PlaceOpening, adding: PlaceAdding) =
    PlaceLinks(
        onOpen = { opening.open(it, null) },
        onFavorite = viewModel::toggleFavorite,
        onAdd = adding::open,
        onCorrect = viewModel::correct,
        hiddenPlaces = uiState.hiddenPlaces,
        added = adding.forMeal
    )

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
    orderLinks: OrderLinks,
    waiting: Waiting,
    album: AlbumRequest,
    onAdd: (String) -> Unit,
    onProposed: () -> Unit
) {
    val backStack = rememberNavBackStack(MapKey)
    OpenAskedAlbum(album, opening, backStack)
    val dock: @Composable () -> Unit = {
        HomeDock(orderLinks.orders, orderLinks::openStrip, waiting.stripFor(crew), { UpdateStrip() }) { placed ->
            BeefDock(
                current = backStack.last(),
                onSelect = { backStack.switchTo(it) },
                onRateMeal = {
                    waiting.gate.through { pages.add(RecordMealKey(uiState.selected?.id, isChosen = false)) }
                },
                modifier = placed
            )
        }
    }
    Tabs(
        backStack = backStack,
        mapScreen = {
            // À part : l'accueil garde sa position et ses filtres quand une page de choix se ferme.
            val choose: ChooseViewModel = viewModel(factory = ChooseViewModel.Factory)
            MapTab(crew, uiState, choose, mapActions(viewModel, choose, opening, pages, onAdd), dock)
        },
        outingsScreen = {
            OutingsTab(crew, uiState.places + uiState.hiddenPlaces, pages, waiting.gate, album, onProposed, dock)
        },
        // Sous un lieu ouvert, TalkBack ne doit lire que le lieu.
        modifier = if (opening.isOpen) Modifier.clearAndSetSemantics { } else Modifier
    )
    uiState.find(opening.placeId)?.let { place ->
        val actions = PlaceActions(
            onClose = opening::close,
            onRecordMeal = { waiting.gate.through { pages.add(RecordMealKey(place.id, isChosen = true)) } },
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
    choose: ChooseViewModel,
    opening: PlaceOpening,
    pages: MutableList<NavKey>,
    onAdd: (String) -> Unit
) = MapActions(
    onSelect = viewModel::select,
    onOpen = { place, from -> opening.open(place.id, from) },
    onFavorite = viewModel::toggleFavorite,
    location = LocationActions(
        onAnswer = { isAllowed -> if (isAllowed) choose.locate() else choose.onLocationRefused() },
        onListOpened = choose::locateIfUnknown
    ),
    panel = PlacesPanelActions(
        onOpenPlace = { opening.open(it, null) },
        onFilter = choose::filter,
        onAddPlace = onAdd,
        onAround = { pages.add(AroundKey()) },
        onDraw = { pages.add(DrawKey) },
        onBudget = { pages.add(BudgetKey) }
    ),
    top = TopActions(
        onOpenCrew = { pages.add(CrewKey) },
        onOpenNotifications = { pages.add(NotificationsKey) }
    )
)

@Composable
private fun MapTab(
    crew: Crew,
    uiState: PlacesUiState,
    choose: ChooseViewModel,
    actions: MapActions,
    dock: @Composable () -> Unit
) {
    val chosen by choose.uiState.collectAsStateWithLifecycle()
    MapScreen(MapContent(crew, uiState, chosen, rememberCrewStatus()), actions, dock)
}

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
    places: List<Place>,
    pages: MutableList<NavKey>,
    gate: CrewGate,
    albumRequest: AlbumRequest,
    onProposed: () -> Unit,
    dock: @Composable () -> Unit
) {
    val exits = OutingsExits(
        onOpenCrew = { pages.add(CrewKey) },
        onOpenNotifications = { pages.add(NotificationsKey) },
        onOpenMeal = { pages.add(MealKey(it)) },
        onOpenOuting = { pages.add(OutingKey(it)) },
        onPlan = gate::through,
        onProposed = onProposed
    )
    OutingsScreen(
        crew = crew,
        status = rememberCrewStatus(),
        places = places,
        viewModel = viewModel(factory = OutingsViewModel.Factory),
        album = viewModel(factory = AlbumViewModel.Factory),
        exits = exits,
        isOnTop = pages.size == 1,
        albumRequest = albumRequest,
        dock = dock
    )
}

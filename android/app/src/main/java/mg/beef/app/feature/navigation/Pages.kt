package mg.beef.app.feature.navigation

import androidx.compose.animation.core.snap
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.LightSystemIcons
import mg.beef.app.feature.choose.ui.ChooseViewModel
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.meal.ui.AddedPlace
import mg.beef.app.feature.meal.ui.MealExits
import mg.beef.app.feature.meal.ui.MealScreen
import mg.beef.app.feature.meal.ui.PlannedMeal
import mg.beef.app.feature.meal.ui.RecordMealExits
import mg.beef.app.feature.meal.ui.RecordMealScreen
import mg.beef.app.feature.meal.ui.RecordStart
import mg.beef.app.feature.meal.ui.toMillis
import mg.beef.app.feature.menu.ui.DishScreen
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.outing.ui.OutingPage
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.PlaceActions
import mg.beef.app.feature.place.ui.PlaceScreen
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.SessionUiState

/** Fond transparent de la pile : les onglets et le lieu ouvert, qui restent vivants dessous. */
@Serializable
data object NoPageKey : NavKey

/**
 * [isChosen] : la saisie part d'un lieu connu, qui s'impose alors. [orderId] : elle suit une commande servie.
 * [planned] : elle clôt une sortie.
 */
@Serializable
data class RecordMealKey(
    val placeId: String?,
    val isChosen: Boolean,
    val orderId: String? = null,
    val planned: PlannedMeal? = null
) : NavKey

@Serializable
data class MealKey(val mealId: String, val startsWithRating: Boolean = false) : NavKey

@Serializable
data class DishKey(val placeId: String, val dishId: String? = null) : NavKey

@Serializable
data class OutingKey(val outingId: String) : NavKey

/** Pages de « Choisir où manger » : elles partagent la position, oubliée quand la dernière se ferme. */
sealed interface ChooseKey : NavKey

/** [startsPicking] : ouverte par le tirage, pour choisir un point seulement. */
@Serializable
data class AroundKey(val startsPicking: Boolean = false) : ChooseKey

@Serializable
data object DrawKey : ChooseKey

/** Trouver où manger avec une somme donnée. */
@Serializable
data object BudgetKey : ChooseKey

/** Le jeu des goûts, un aliment à la fois. */
@Serializable
data object TasteGameKey : NavKey

/** Mes réponses, à relire et à changer. */
@Serializable
data object TastesKey : NavKey

/** Lieu ouvert depuis une page : la fermer y ramène. */
@Serializable
data class PlaceKey(val placeId: String) : NavKey

/** Retire la page du dessus, jamais le fond. Un double appui sur « Fermer » n'en retire qu'une. */
fun MutableList<NavKey>.closePage(page: NavKey) {
    if (size > 1 && last() == page) removeAt(lastIndex)
}

/** Mon compte, et ce que je peux y faire. */
class PageAccount(val session: SessionUiState, val actions: CrewActions, val onOpenAlbum: () -> Unit = { })

/** Ce que les pages ont en commun. [onUsefulAction] : la personne vient d'enregistrer un repas ou une sortie. */
class PageContext(
    val crew: Crew,
    val account: PageAccount,
    val places: List<Place>,
    val placeLinks: PlaceLinks,
    val orderLinks: OrderLinks,
    val onUsefulAction: () -> Unit = { }
) {
    val gate: CrewGate get() = orderLinks.gate

    /** Lieux masqués compris, pour ce qui parle d'un ancien repas. */
    val knownPlaces: List<Place> get() = places + placeLinks.hiddenPlaces

    fun find(placeId: String): Place? = knownPlaces.find { it.id == placeId }
}

/**
 * [onOpen] et [onAdd] se passent sous les pages. [onAdd] reçoit le nom déjà tapé. [hiddenPlaces] : masqués par
 * l'administration, seuls les anciens repas et les sorties déjà prévues y mènent.
 */
class PlaceLinks(
    val onOpen: (String) -> Unit,
    val onFavorite: (Place) -> Unit,
    val onAdd: (String) -> Unit,
    val onCorrect: (before: Place, after: Place) -> Unit = { _, _ -> },
    val hiddenPlaces: List<Place> = emptyList(),
    val added: AddedPlace? = null
)

/** Pages posées au-dessus des onglets. */
@Composable
fun Pages(pages: NavBackStack<NavKey>, context: PageContext, choose: ChooseViewModel, modifier: Modifier = Modifier) {
    val slideIn = slideInVertically(BeefMotion.surface()) { it }
    val slideOut = slideOutVertically(BeefMotion.close()) { it }
    // La page du dessous ne bouge pas, mais reste là jusqu'à être couverte.
    val hold = slideOutVertically(BeefMotion.surface()) { 0 }
    // Une page garde le contenu de son ouverture : elle relit ici ce qui a changé depuis.
    val latest by rememberUpdatedState(context)
    NavDisplay(
        backStack = pages,
        onBack = { pages.closePage(pages.last()) },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        transitionSpec = { slideIn togetherWith hold },
        popTransitionSpec = { slideInVertically(snap()) { 0 } togetherWith slideOut },
        predictivePopTransitionSpec = { slideInVertically(snap()) { 0 } togetherWith slideOut },
        entryProvider = entryProvider {
            entry<NoPageKey> { Box(Modifier.fillMaxSize()) }
            profileEntries(pages) { latest }
            entry<RecordMealKey> { key -> RecordMealPage(key, pages, latest) }
            entry<MealKey> { key -> MealPage(key, pages, latest) }
            chooseEntries(pages, { latest }, choose)
            budgetEntries(pages, { latest }, choose)
            tasteEntries(pages) { latest }
            orderEntries(pages) { latest.orderLinks }
            entry<PlaceKey> { key -> PlacePage(key, pages, latest) }
            entry<DishKey> { key ->
                val menu = latest.find(key.placeId)?.dishes.orEmpty()
                DishScreen(key.placeId, menu, menu.find { it.id == key.dishId }, onClose = { pages.closePage(key) })
            }
            entry<OutingKey> { key -> PlannedOutingPage(key, pages, latest) }
        },
        modifier = modifier
    )
}

@Composable
private fun PlannedOutingPage(key: OutingKey, pages: NavBackStack<NavKey>, context: PageContext) {
    val recordMeal = { outing: PlannedOuting ->
        context.gate.through {
            val planned = PlannedMeal(outing.id, outing.plannedAt.toMillis())
            pages.add(RecordMealKey(outing.placeId, isChosen = outing.placeId != null, planned = planned))
        }
    }
    OutingPage(key.outingId, context.knownPlaces, context.crew, { pages.closePage(key) }, recordMeal)
}

@Composable
private fun MealPage(key: MealKey, pages: NavBackStack<NavKey>, context: PageContext) {
    val exits = MealExits(
        onClose = { pages.closePage(key) },
        onOpenPlace = { id ->
            pages.closePage(key)
            context.placeLinks.onOpen(id)
        },
        onAddDish = { placeId -> pages.add(DishKey(placeId)) }
    )
    MealScreen(key.mealId, key.startsWithRating, context.knownPlaces, context.crew, exits)
}

@Composable
private fun PlacePage(key: PlaceKey, pages: NavBackStack<NavKey>, context: PageContext) {
    val place = context.find(key.placeId) ?: return
    LightSystemIcons()
    val actions = PlaceActions(
        onClose = { pages.closePage(key) },
        onRecordMeal = { context.gate.through { pages.add(RecordMealKey(place.id, isChosen = true)) } },
        edits = pages.editsOf(place.id),
        onFavorite = { context.placeLinks.onFavorite(place) },
        onStartOrder = { mode -> context.orderLinks.start(place.id, mode) },
        onOpenOrder = { context.orderLinks.at(place.id)?.let(context.orderLinks::open) }
    )
    PlaceScreen(place, context.crew, hasOrder = context.orderLinks.at(place.id) != null, actions)
}

@Composable
private fun RecordMealPage(key: RecordMealKey, pages: NavBackStack<NavKey>, context: PageContext) {
    val exits = RecordMealExits(
        onClose = { pages.closePage(key) },
        onRecorded = { mealId ->
            pages.closePage(key)
            // La sortie est close : sa page n'a plus rien à montrer sous celle du repas.
            pages.removeAll { it is OutingKey && it.outingId == key.planned?.outingId }
            pages.add(MealKey(mealId, startsWithRating = true))
            context.onUsefulAction()
        },
        onAddDish = { placeId -> pages.add(DishKey(placeId)) },
        onAddPlace = context.placeLinks.onAdd
    )
    val memberIds = context.crew.members.map { it.id }.toSet()
    val start = RecordStart(key.placeId, key.isChosen, memberIds, key.orderId, key.planned)
    RecordMealScreen(start, context.knownPlaces, context.crew, exits, added = context.placeLinks.added)
}

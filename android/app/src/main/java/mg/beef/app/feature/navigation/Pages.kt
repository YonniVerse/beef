package mg.beef.app.feature.navigation

import androidx.compose.animation.core.snap
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.CrewPage
import mg.beef.app.feature.meal.ui.MealExits
import mg.beef.app.feature.meal.ui.MealScreen
import mg.beef.app.feature.meal.ui.RecordMealExits
import mg.beef.app.feature.meal.ui.RecordMealScreen
import mg.beef.app.feature.menu.ui.DishScreen
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.SessionUiState

/** Fond transparent de la pile : les onglets et le lieu ouvert, qui restent vivants dessous. */
@Serializable
data object NoPageKey : NavKey

@Serializable
data object CrewKey : NavKey

/** [isChosen] : la saisie part de la page du lieu, qui s'impose alors. */
@Serializable
data class RecordMealKey(val placeId: String?, val isChosen: Boolean) : NavKey

@Serializable
data class MealKey(val mealId: String, val startsWithRating: Boolean = false) : NavKey

@Serializable
data class DishKey(val placeId: String, val dishId: String? = null) : NavKey

/** Retire la page du dessus, jamais le fond. Un double appui sur « Fermer » n'en retire qu'une. */
fun MutableList<NavKey>.closePage(page: NavKey) {
    if (size > 1 && last() == page) removeAt(lastIndex)
}

/** Ce que les pages ont en commun. */
class PageContext(
    val crew: Crew,
    val session: SessionUiState,
    val crewActions: CrewActions,
    val places: List<Place>,
    val onOpenPlace: (String) -> Unit
)

/** Pages posées au-dessus des onglets. */
@Composable
fun Pages(pages: NavBackStack<NavKey>, context: PageContext, modifier: Modifier = Modifier) {
    val slideIn = slideInVertically(BeefMotion.surface()) { it }
    val slideOut = slideOutVertically(BeefMotion.close()) { it }
    // La page du dessous ne bouge pas, mais reste là jusqu'à être couverte.
    val hold = slideOutVertically(BeefMotion.surface()) { 0 }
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
            entry<CrewKey> { key ->
                CrewPage(context.crew, context.session, context.crewActions, onClose = { pages.closePage(key) })
            }
            entry<RecordMealKey> { key -> RecordMealPage(key, pages, context) }
            entry<MealKey> { key ->
                val exits = MealExits(
                    onClose = { pages.closePage(key) },
                    onOpenPlace = { id ->
                        pages.closePage(key)
                        context.onOpenPlace(id)
                    },
                    onAddDish = { placeId -> pages.add(DishKey(placeId)) }
                )
                MealScreen(key.mealId, key.startsWithRating, context.places, exits)
            }
            entry<DishKey> { key ->
                val menu = context.places.find { it.id == key.placeId }?.dishes.orEmpty()
                DishScreen(key.placeId, menu, menu.find { it.id == key.dishId }, onClose = { pages.closePage(key) })
            }
        },
        modifier = modifier
    )
}

@Composable
private fun RecordMealPage(key: RecordMealKey, pages: NavBackStack<NavKey>, context: PageContext) {
    val exits = RecordMealExits(
        onClose = { pages.closePage(key) },
        onRecorded = { mealId ->
            pages.closePage(key)
            pages.add(MealKey(mealId, startsWithRating = true))
        },
        onAddDish = { placeId -> pages.add(DishKey(placeId)) }
    )
    RecordMealScreen(key.placeId, key.isChosen, context.places, context.crew, exits)
}

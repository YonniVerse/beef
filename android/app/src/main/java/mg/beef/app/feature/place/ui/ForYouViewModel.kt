package mg.beef.app.feature.place.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import mg.beef.app.BeefApplication
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.taste.domain.DishSuggestion
import mg.beef.app.feature.taste.domain.TasteEngine
import mg.beef.app.feature.taste.domain.TasteRepository

private const val MOST_DISHES = 3

/** Les plats d'une carte qui me ressemblent. */
class ForYouViewModel(
    private val repository: TasteRepository,
    private val now: () -> Long,
    private val dispatcher: CoroutineDispatcher
) : ViewModel() {
    /** Trois plats au plus, chacun avec une raison. Un plat que j'ai mal noté n'y est pas, même d'une famille aimée. */
    fun dishesFor(personId: String, dishes: List<Dish>): Flow<List<DishSuggestion>> = repository.memory.map { memory ->
        TasteEngine(memory, now()).rankDishes(dishes, listOf(personId))
            .filter { it.reason != null && it.score > 0 }
            .take(MOST_DISHES)
    }.flowOn(dispatcher)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                ForYouViewModel(services.tasteRepository, System::currentTimeMillis, Dispatchers.Default)
            }
        }
    }
}

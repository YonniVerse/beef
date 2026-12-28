package mg.beef.app.feature.meal.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.feature.meal.domain.DishChoice
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.MealEditRepository
import mg.beef.app.feature.meal.domain.MealFacts
import mg.beef.app.feature.meal.domain.MealRepository
import mg.beef.app.feature.meal.domain.RatingDraft
import mg.beef.app.feature.place.domain.Spot

/** [meal] nul après la lecture : le repas n'existe plus. */
data class MealUiState(val meal: Meal? = null, val isLoaded: Boolean = false, val spots: List<Spot> = emptyList())

class MealViewModel(
    private val mealId: String,
    private val repository: MealRepository,
    private val edits: MealEditRepository,
    spots: Flow<List<Spot>>
) : ViewModel() {
    val uiState: StateFlow<MealUiState> = combine(
        repository.observe(mealId),
        spots.onStart {
            emit(emptyList())
        }
    ) { meal, known ->
        MealUiState(meal, isLoaded = true, known)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MealUiState())

    init {
        viewModelScope.launch { repository.refresh(mealId) }
    }

    fun rate(draft: RatingDraft) {
        val meal = uiState.value.meal?.takeIf(draft::isComplete) ?: return
        viewModelScope.launch { repository.rate(mealId, draft.toRating(meal)) }
    }

    fun addPhotos(photoIds: List<String>) {
        viewModelScope.launch { repository.addPhotos(mealId, photoIds) }
    }

    fun fillShare(personId: String, dishes: List<DishChoice>) {
        viewModelScope.launch { edits.fillShare(mealId, personId, dishes) }
    }

    /** « Moi aussi » : le même plat, dans la même taille. */
    fun takeToo(dish: MealDish) {
        val meal = uiState.value.meal ?: return
        fillShare(meal.selfId, meal.myDishes.toChoices().filter { it.dishId != dish.id } + dish.toChoice())
    }

    fun setPresence(isPresent: Boolean) {
        viewModelScope.launch { edits.setPresence(mealId, isPresent) }
    }

    fun correct(after: MealFacts) {
        val before = uiState.value.meal?.facts ?: return
        viewModelScope.launch { edits.correct(mealId, before, after) }
    }

    fun delete() {
        viewModelScope.launch { edits.delete(mealId) }
    }

    fun onRevealSeen() {
        viewModelScope.launch { repository.markRevealSeen(mealId) }
    }

    companion object {
        fun factory(mealId: String) = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                val spots = services.placeRepository.spots
                MealViewModel(mealId, services.mealRepository, services.mealEditRepository, spots)
            }
        }
    }
}

val Meal.facts: MealFacts get() = MealFacts(eatenAt.toMillis(), extras)

fun MealDish.toChoice() = DishChoice(id, sizeLabel)

fun List<MealDish>.toChoices(): List<DishChoice> = map { it.toChoice() }

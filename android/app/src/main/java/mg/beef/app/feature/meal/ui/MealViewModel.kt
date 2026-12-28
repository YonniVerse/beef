package mg.beef.app.feature.meal.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealRepository
import mg.beef.app.feature.meal.domain.RatingDraft

/** [meal] nul après la lecture : le repas n'existe plus. */
data class MealUiState(val meal: Meal? = null, val isLoaded: Boolean = false)

class MealViewModel(private val mealId: String, private val repository: MealRepository) : ViewModel() {
    val uiState: StateFlow<MealUiState> = repository.observe(mealId).map { MealUiState(it, isLoaded = true) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, MealUiState())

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

    fun onRevealSeen() {
        viewModelScope.launch { repository.markRevealSeen(mealId) }
    }

    companion object {
        fun factory(mealId: String) = viewModelFactory {
            initializer { MealViewModel(mealId, repository()) }
        }

        private fun CreationExtras.repository() = (this[APPLICATION_KEY] as BeefApplication).services.mealRepository
    }
}

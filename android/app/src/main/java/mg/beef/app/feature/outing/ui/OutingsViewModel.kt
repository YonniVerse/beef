package mg.beef.app.feature.outing.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.LocalDateTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.feature.meal.ui.toMillis
import mg.beef.app.feature.outing.domain.CalendarMeal
import mg.beef.app.feature.outing.domain.OutingAnswer
import mg.beef.app.feature.outing.domain.OutingRepository
import mg.beef.app.feature.outing.domain.PlannedOuting

/** [isLoaded] : avant la première lecture, une sortie absente n'est pas une sortie annulée. */
data class OutingsUiState(
    val outings: List<PlannedOuting> = emptyList(),
    val meals: List<CalendarMeal> = emptyList(),
    val isLoaded: Boolean = false
)

class OutingsViewModel(private val repository: OutingRepository) : ViewModel() {
    val uiState: StateFlow<OutingsUiState> =
        combine(repository.plannedOutings(), repository.calendarMeals()) { outings, meals ->
            OutingsUiState(outings, meals, isLoaded = true)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, OutingsUiState())

    fun propose(plannedAt: LocalDateTime, placeId: String?) {
        viewModelScope.launch { repository.propose(plannedAt.toMillis(), placeId) }
    }

    /** Valider sans rien changer n'envoie rien : la bande serait prévenue pour rien. */
    fun change(outing: PlannedOuting, plannedAt: LocalDateTime, placeId: String?) {
        if (plannedAt == outing.plannedAt && placeId == outing.placeId) return
        viewModelScope.launch { repository.change(outing.id, plannedAt.toMillis(), placeId) }
    }

    fun answer(outing: PlannedOuting, answer: OutingAnswer) {
        viewModelScope.launch { repository.answer(outing.id, answer) }
    }

    fun cancel(outing: PlannedOuting) {
        viewModelScope.launch { repository.cancel(outing.id) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { OutingsViewModel((this[APPLICATION_KEY] as BeefApplication).services.outingRepository) }
        }
    }
}

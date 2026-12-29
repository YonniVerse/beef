package mg.beef.app.feature.goal.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.feature.album.domain.AlbumRepository
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.goal.domain.Goal
import mg.beef.app.feature.goal.domain.GoalPlan
import mg.beef.app.feature.goal.domain.GoalRepository
import mg.beef.app.feature.profile.domain.CrewFigures
import mg.beef.app.feature.profile.domain.ProfileRepository

@Immutable
data class GoalsUiState(
    val goals: List<Goal> = emptyList(),
    val nextOutingAt: Long? = null,
    val figures: CrewFigures? = null,
    val meals: List<MealPhotos> = emptyList()
)

/** Objectifs, chiffres et photos de la bande, pour sa page. */
class GoalsViewModel(private val repository: GoalRepository, profile: ProfileRepository, album: AlbumRepository) :
    ViewModel() {
    val uiState: StateFlow<GoalsUiState> = combine(
        repository.goals.map { it to repository.nextOutingAt() },
        profile.crewFigures,
        album.meals()
    ) { (goals, nextOutingAt), figures, meals -> GoalsUiState(goals, nextOutingAt, figures, meals) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, GoalsUiState())

    /** Sans [edited], un nouvel objectif. */
    fun save(edited: Goal?, plan: GoalPlan) {
        viewModelScope.launch { if (edited == null) repository.add(plan) else repository.change(edited, plan) }
    }

    fun remove(goal: Goal) {
        viewModelScope.launch { repository.remove(goal.id) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                GoalsViewModel(services.goalRepository, services.profileRepository, services.albumRepository)
            }
        }
    }
}

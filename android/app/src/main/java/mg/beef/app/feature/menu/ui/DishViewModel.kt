package mg.beef.app.feature.menu.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.core.data.newId
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishForm
import mg.beef.app.feature.menu.domain.DishFormError
import mg.beef.app.feature.menu.domain.MenuRepository

@Immutable
data class DishUiState(val error: DishFormError? = null, val savedId: String? = null)

/** Ajoute un plat à la carte d'un lieu, ou corrige un plat connu. */
class DishViewModel(private val repository: MenuRepository) : ViewModel() {
    private val mutableUiState = MutableStateFlow(DishUiState())
    val uiState: StateFlow<DishUiState> = mutableUiState.asStateFlow()
    private var saving: Job? = null

    /** [menu] est la carte du lieu, [known] le plat à corriger. */
    fun save(placeId: String, form: DishForm, menu: List<Dish>, known: Dish?) {
        if (saving?.isActive == true || uiState.value.savedId != null) return
        val error = form.findError(others = menu.filter { it.id != known?.id })
        mutableUiState.update { it.copy(error = error) }
        if (error != null) return
        val dish = form.toDish(known?.id ?: newId(), known)
        saving = viewModelScope.launch {
            if (known == null) repository.add(placeId, dish) else repository.correct(placeId, known, dish)
            mutableUiState.update { it.copy(savedId = dish.id) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { DishViewModel((this[APPLICATION_KEY] as BeefApplication).services.menuRepository) }
        }
    }
}

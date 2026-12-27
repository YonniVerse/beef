package mg.beef.app.feature.place.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceRepository
import mg.beef.app.feature.place.domain.orderedFrom

/** [focusedId] est un lieu à montrer sur le plan, demandé hors des fiches : appui sur un point, lieu ajouté. */
@Immutable
data class PlacesUiState(
    val places: List<Place> = emptyList(),
    val selectedId: String? = null,
    val focusedId: String? = null,
    val hasFailed: Boolean = false
) {
    val selected: Place? get() = places.find { it.id == selectedId }
}

class PlacesViewModel(private val repository: PlaceRepository) : ViewModel() {
    private val mutableUiState = MutableStateFlow(PlacesUiState())
    val uiState: StateFlow<PlacesUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.places
                .catch { cause ->
                    if (cause !is IOException) throw cause
                    mutableUiState.update { it.copy(hasFailed = true) }
                }
                .collect { places ->
                    val ordered = places.orderedFrom(CityArea.center)
                    mutableUiState.update { it.copy(places = ordered) }
                }
        }
    }

    /** La fiche au centre a changé. */
    fun select(id: String) = mutableUiState.update { it.copy(selectedId = id) }

    fun focus(id: String) = mutableUiState.update { it.copy(focusedId = id) }

    fun onFocused() = mutableUiState.update { it.copy(focusedId = null) }

    companion object {
        val Factory = viewModelFactory {
            initializer { PlacesViewModel((this[APPLICATION_KEY] as BeefApplication).placeRepository) }
        }
    }
}

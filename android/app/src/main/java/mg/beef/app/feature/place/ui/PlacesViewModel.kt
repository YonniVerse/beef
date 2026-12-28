package mg.beef.app.feature.place.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.core.domain.Refusal
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceRepository

/** [selectedId] est le lieu dont la fiche est posée sur le plan : touché, ou tout juste ajouté. */
@Immutable
data class PlacesUiState(
    val places: List<Place> = emptyList(),
    /** Masqués par l'administration : ouverts depuis un ancien repas seulement. */
    val hiddenPlaces: List<Place> = emptyList(),
    val selectedId: String? = null,
    val isLoaded: Boolean = false,
    val refusal: Refusal? = null
) {
    val selected: Place? get() = places.find { it.id == selectedId }

    fun find(id: String?): Place? = (places + hiddenPlaces).find { it.id == id }
}

class PlacesViewModel(private val repository: PlaceRepository) : ViewModel() {
    private val mutableUiState = MutableStateFlow(PlacesUiState())
    val uiState: StateFlow<PlacesUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.places.collect { places ->
                val (hidden, shown) = places.partition { it.isHidden }
                val ordered = shown.sortedBy { CityArea.center.metersTo(it.position) }
                mutableUiState.update { it.copy(places = ordered, hiddenPlaces = hidden, isLoaded = true) }
            }
        }
        viewModelScope.launch {
            repository.refusal.collect { refusal -> mutableUiState.update { it.copy(refusal = refusal) } }
        }
    }

    fun dismissRefusal(id: Long) {
        viewModelScope.launch { repository.dismissRefusal(id) }
    }

    fun toggleFavorite(place: Place) {
        viewModelScope.launch { repository.setFavorite(place.id, !place.isFavorite) }
    }

    /** Nul : la fiche se ferme. */
    fun select(id: String?) = mutableUiState.update { it.copy(selectedId = id) }

    /** Le serveur a le dernier mot : un refus rend les anciennes valeurs, avec un message. */
    fun correct(before: Place, after: Place) {
        viewModelScope.launch { repository.correct(before, after) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { PlacesViewModel((this[APPLICATION_KEY] as BeefApplication).services.placeRepository) }
        }
    }
}

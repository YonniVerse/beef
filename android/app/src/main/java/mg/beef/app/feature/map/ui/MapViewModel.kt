package mg.beef.app.feature.map.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mg.beef.app.feature.map.data.AssetDistrictRepository
import mg.beef.app.feature.map.data.DistrictRepository
import mg.beef.app.feature.map.domain.District
import mg.beef.app.feature.map.domain.DistrictState
import mg.beef.app.feature.map.domain.GeoPoint

/** [state] est l'état obtenu après l'appui : il distingue deux appuis successifs au même point. */
@Immutable
data class DistrictTouch(val district: District, val point: GeoPoint, val state: DistrictState)

@Immutable
data class MapUiState(
    val districts: List<District> = emptyList(),
    val states: Map<String, DistrictState> = emptyMap(),
    val lastTouch: DistrictTouch? = null
) {
    fun stateOf(district: District): DistrictState = states[district.id] ?: DistrictState.EMPTY
}

class MapViewModel(private val repository: DistrictRepository) : ViewModel() {
    private val mutableUiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            val districts = repository.loadDistricts()
            mutableUiState.update { it.copy(districts = districts) }
        }
    }

    fun onMapTouched(point: GeoPoint) {
        mutableUiState.update { current ->
            val district = current.districts.find { it.contains(point) } ?: return
            val state = current.stateOf(district).next()
            current.copy(
                states = current.states + (district.id to state),
                lastTouch = DistrictTouch(district, point, state)
            )
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                MapViewModel(AssetDistrictRepository(application.assets, Dispatchers.IO))
            }
        }
    }
}

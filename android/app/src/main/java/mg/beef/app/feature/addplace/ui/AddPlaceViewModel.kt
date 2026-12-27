package mg.beef.app.feature.addplace.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.io.IOException
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.feature.addplace.data.GpsLocator
import mg.beef.app.feature.addplace.domain.Fix
import mg.beef.app.feature.addplace.domain.Locator
import mg.beef.app.feature.addplace.domain.PlaceDraft
import mg.beef.app.feature.addplace.domain.PlaceName
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceRepository
import mg.beef.app.feature.place.domain.PlaceType

sealed interface LocationStatus {
    data object Searching : LocationStatus

    data class Found(val fix: Fix) : LocationStatus

    data object OutOfCity : LocationStatus

    data object Refused : LocationStatus

    data object NotFound : LocationStatus
}

enum class AddPlaceError { INVALID_NAME, ALREADY_KNOWN }

@Immutable
data class AddPlaceUiState(
    val location: LocationStatus = LocationStatus.Searching,
    val error: AddPlaceError? = null,
    val addedId: String? = null
)

class AddPlaceViewModel(private val repository: PlaceRepository, private val locator: Locator) : ViewModel() {
    private val mutableUiState = MutableStateFlow(AddPlaceUiState())
    val uiState: StateFlow<AddPlaceUiState> = mutableUiState.asStateFlow()
    private var submission: Job? = null
    private var warnedDraft: PlaceDraft? = null

    /** À chaque ouverture du panneau. */
    fun start() {
        mutableUiState.value = AddPlaceUiState()
        warnedDraft = null
    }

    fun locate() {
        viewModelScope.launch {
            val fix = locator.locate()
            val status = when {
                fix == null -> LocationStatus.NotFound
                CityArea.contains(fix.position) -> LocationStatus.Found(fix)
                else -> LocationStatus.OutOfCity
            }
            mutableUiState.update { it.copy(location = status) }
        }
    }

    fun onLocationRefused() = mutableUiState.update { it.copy(location = LocationStatus.Refused) }

    /** Un lieu qui semble déjà sur la carte est signalé une fois ; confirmer le même nom et le même type l'ajoute. */
    fun submit(typedName: String, type: PlaceType, position: GeoPoint) {
        if (submission?.isActive == true || uiState.value.addedId != null) return
        val name = PlaceName.parse(typedName)
        if (name == null) {
            mutableUiState.update { it.copy(error = AddPlaceError.INVALID_NAME) }
            return
        }
        submission = viewModelScope.launch { add(PlaceDraft(name, type, position)) }
    }

    private suspend fun add(draft: PlaceDraft) {
        val isConfirmed = warnedDraft?.let { it.name == draft.name && it.type == draft.type } == true
        if (!isConfirmed && draft.findTwin(knownPlaces()) != null) {
            warnedDraft = draft
            mutableUiState.update { it.copy(error = AddPlaceError.ALREADY_KNOWN) }
            return
        }
        val place = Place(newId(), draft.name.value, draft.type, draft.position)
        repository.add(place)
        mutableUiState.update { it.copy(error = null, addedId = place.id) }
    }

    // Lieux illisibles : l'écran de la carte le dit déjà, et cela n'empêche pas d'en ajouter un.
    private suspend fun knownPlaces(): List<Place> = try {
        repository.places.first()
    } catch (_: IOException) {
        emptyList()
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun newId(): String = Uuid.generateV7().toString()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as BeefApplication
                AddPlaceViewModel(application.placeRepository, GpsLocator(application))
            }
        }
    }
}

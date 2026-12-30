package mg.beef.app.feature.choose.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mg.beef.app.feature.addplace.data.GpsLocator
import mg.beef.app.feature.addplace.domain.Locator
import mg.beef.app.feature.choose.domain.DrawRequest
import mg.beef.app.feature.choose.domain.PlaceDraw
import mg.beef.app.feature.choose.domain.PlaceFilter
import mg.beef.app.feature.choose.domain.draw
import mg.beef.app.feature.choose.domain.drawTo
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.taste.domain.PlaceSuggestion
import mg.beef.app.feature.taste.domain.drawByTaste

/** Une dizaine de fiches passent avant celle du lieu tiré. */
private const val SLIP_COUNT = 11

/** Point autour duquel chercher. */
sealed interface Here {
    data object Unknown : Here

    data object Searching : Here

    /** [isPicked] : choisi sur le plan, et non donné par le téléphone. */
    data class At(val point: GeoPoint, val isPicked: Boolean) : Here

    data object Refused : Here

    data object NotFound : Here

    data object OutOfCity : Here
}

@Immutable
data class ChooseUiState(
    val here: Here = Here.Unknown,
    val filter: PlaceFilter = PlaceFilter(),
    val request: DrawRequest = DrawRequest(),
    val draw: PlaceDraw? = null
) {
    val point: GeoPoint? get() = (here as? Here.At)?.point
}

/** La position reste dans cette mémoire vive : ni écrite sur le téléphone, ni envoyée, oubliée en sortant. */
class ChooseViewModel(private val locator: Locator, private val random: Random = Random.Default) : ViewModel() {
    private val mutableUiState = MutableStateFlow(ChooseUiState())
    val uiState: StateFlow<ChooseUiState> = mutableUiState.asStateFlow()
    private var search: Job? = null

    /** Un point choisi à la main ou une position déjà trouvée reste affiché pendant la recherche. */
    fun locate() {
        if (search?.isActive == true) return
        mutableUiState.update { if (it.here is Here.At) it else it.copy(here = Here.Searching) }
        search = viewModelScope.launch {
            val point = locator.locate()?.position
            val found = when {
                point == null -> Here.NotFound
                CityArea.contains(point) -> Here.At(point, isPicked = false)
                else -> Here.OutOfCity
            }
            mutableUiState.update { it.copy(here = found) }
        }
    }

    /** Revenir sur une page ne remplace pas un point déjà connu. */
    fun locateIfUnknown() {
        if (uiState.value.here is Here.Unknown) locate()
    }

    fun onLocationRefused() = moveTo(Here.Refused)

    fun pick(point: GeoPoint) = moveTo(Here.At(point, isPicked = true))

    fun filter(filter: PlaceFilter) = mutableUiState.update { it.copy(filter = filter) }

    fun ask(request: DrawRequest) = mutableUiState.update { it.copy(request = request) }

    /**
     * Tire un lieu parmi [candidates]. Relancer écarte celui qui vient de sortir. Avec [byTaste], qui les classe tous,
     * ce qui plaît sort plus souvent.
     */
    fun draw(candidates: List<Place>, byTaste: List<PlaceSuggestion>? = null) = mutableUiState.update { state ->
        val previousId = state.draw?.winner?.id
        val draw = if (byTaste == null) {
            candidates.draw(previousId, SLIP_COUNT, random)
        } else {
            byTaste.drawByTaste(previousId, random)?.let { candidates.drawTo(it.place, SLIP_COUNT, random) }
        }
        state.copy(draw = draw)
    }

    fun closeDraw() = mutableUiState.update { it.copy(draw = null) }

    /** Toutes les pages de choix sont fermées. */
    fun forget() {
        search?.cancel()
        mutableUiState.value = ChooseUiState()
    }

    private fun moveTo(here: Here) {
        search?.cancel()
        mutableUiState.update { it.copy(here = here) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { ChooseViewModel(GpsLocator(checkNotNull(this[APPLICATION_KEY]))) }
        }
    }
}

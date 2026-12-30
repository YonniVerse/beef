package mg.beef.app.feature.choose.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import mg.beef.app.BeefApplication
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.taste.domain.PlaceRequest
import mg.beef.app.feature.taste.domain.PlaceSuggestions
import mg.beef.app.feature.taste.domain.TasteEngine
import mg.beef.app.feature.taste.domain.TasteRepository

/** Parmi quels lieux tirer, et pour qui. */
data class TasteDrawRequest(val places: List<Place>, val request: PlaceRequest)

/** [asked] dit à quelle demande répondent ces [suggestions] : la suivante a pu arriver entre-temps. */
@Immutable
class TasteDrawAnswer(val asked: TasteDrawRequest, val suggestions: PlaceSuggestions)

/** Classe les lieux du tirage selon les goûts, hors du fil de l'interface. */
class TasteDrawViewModel(repository: TasteRepository, now: () -> Long, dispatcher: CoroutineDispatcher) : ViewModel() {
    private val asked = MutableStateFlow<TasteDrawRequest?>(null)

    val answer: StateFlow<TasteDrawAnswer?> = combine(repository.memory, asked.filterNotNull(), ::Pair)
        .conflate()
        .map { (memory, asked) ->
            TasteDrawAnswer(asked, TasteEngine(memory, now()).suggestPlaces(asked.places, asked.request))
        }
        .flowOn(dispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun ask(request: TasteDrawRequest) {
        asked.value = request
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                TasteDrawViewModel(services.tasteRepository, System::currentTimeMillis, Dispatchers.Default)
            }
        }
    }
}

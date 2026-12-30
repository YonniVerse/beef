package mg.beef.app.feature.budget.ui

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mg.beef.app.BeefApplication
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.taste.domain.Budget
import mg.beef.app.feature.taste.domain.PlaceRequest
import mg.beef.app.feature.taste.domain.PlaceSuggestion
import mg.beef.app.feature.taste.domain.PlaceSuggestions
import mg.beef.app.feature.taste.domain.TasteEngine
import mg.beef.app.feature.taste.domain.TasteMemory
import mg.beef.app.feature.taste.domain.TasteRepository

internal const val START_AMOUNT = 60_000L

/** La demande, sans la somme. [companionIds] : ceux qui viennent avec moi. */
@Immutable
data class BudgetForm(
    val isPerPerson: Boolean = false,
    val isShared: Boolean = true,
    val companionIds: Set<String> = emptySet()
)

/**
 * [request] est vide tant que rien n'est demandé, [found] tant que le calcul n'est pas fini. [skipped] : le dernier
 * « Pas ce soir », tant qu'il peut s'annuler.
 */
@Immutable
data class BudgetUiState(
    val form: BudgetForm = BudgetForm(),
    val request: PlaceRequest? = null,
    val found: PlaceSuggestions? = null,
    val skipped: Place? = null
) {
    val isSearching: Boolean get() = request != null && found == null

    /** Une proposition à la fois, les prix sûrs d'abord. */
    val proposal: PlaceSuggestion? get() = found?.let { it.fitting.firstOrNull() ?: it.toCheck.firstOrNull() }
}

/** Le calcul se fait sur [worker] et repart dès que la demande, les lieux ou les goûts changent. */
class BudgetViewModel(
    private val tastes: TasteRepository,
    private val worker: CoroutineDispatcher,
    private val now: () -> Long
) : ViewModel() {
    val amount = TextFieldState(START_AMOUNT.toString())
    private val mutableUiState = MutableStateFlow(BudgetUiState())
    val uiState: StateFlow<BudgetUiState> = mutableUiState.asStateFlow()
    private val places = MutableStateFlow(emptyList<Place>())
    private var saving: Job? = null

    init {
        viewModelScope.launch {
            val requests = uiState.map { it.request }.distinctUntilChanged()
            combine(requests, places, tastes.memory, ::Triple).collectLatest { (request, places, memory) ->
                if (request != null) find(request, places, memory)
            }
        }
    }

    private suspend fun find(request: PlaceRequest, places: List<Place>, memory: TasteMemory) {
        val found = withContext(worker) {
            TasteEngine(memory, now()).suggestPlaces(places, request, onPlace = { ensureActive() })
        }
        mutableUiState.update { if (it.request == request) it.copy(found = found) else it }
    }

    fun follow(known: List<Place>) {
        places.value = known
    }

    /** Changer la demande arrête le calcul en cours. */
    fun edit(change: (BudgetForm) -> BudgetForm) = mutableUiState.update { BudgetUiState(form = change(it.form)) }

    fun setAmount(ariary: Long) = amount.setTextAndPlaceCursorAtEnd(ariary.toString())

    /** [here] n'est jamais demandé ici : il ne sert que s'il est déjà connu. */
    fun ask(crew: Crew, here: GeoPoint?) {
        val ariary = amount.ariary
        if (ariary == 0L) return
        mutableUiState.update { state ->
            val form = state.form
            val request = PlaceRequest(
                personIds = crew.members.map { it.id }.filter { it == crew.selfId || it in form.companionIds },
                budget = Budget(ariary, form.isPerPerson),
                here = here,
                isShared = form.isShared
            )
            BudgetUiState(form, request)
        }
    }

    /** Revient à la demande, gardée telle quelle. */
    fun changeRequest() = edit { it }

    /** Un double appui ne passe qu'un lieu. */
    fun skip(place: Place) {
        if (uiState.value.skipped?.id == place.id) return
        // Retiré tout de suite : la suivante n'attend ni l'écriture ni le nouveau calcul.
        mutableUiState.update { it.copy(found = it.found?.without(place.id), skipped = place) }
        save { tastes.skipTonight(place.id) }
    }

    fun undoSkip() {
        val place = uiState.value.skipped ?: return
        mutableUiState.update { it.copy(skipped = null) }
        save { tastes.undoSkip(place.id) }
    }

    /** L'une après l'autre : une annulation rapide ne doit pas passer avant ce qu'elle annule. */
    private fun save(write: suspend () -> Unit) {
        val previous = saving
        saving = viewModelScope.launch {
            previous?.join()
            write()
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                BudgetViewModel(services.tasteRepository, Dispatchers.Default, System::currentTimeMillis)
            }
        }
    }
}

val TextFieldState.ariary: Long get() = text.toString().toLongOrNull() ?: 0

private fun PlaceSuggestions.without(placeId: String): PlaceSuggestions = copy(
    fitting = fitting.filter { it.place.id != placeId },
    toCheck = toCheck.filter { it.place.id != placeId }
)

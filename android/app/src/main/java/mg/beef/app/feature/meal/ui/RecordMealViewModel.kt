package mg.beef.app.feature.meal.ui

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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mg.beef.app.BeefApplication
import mg.beef.app.core.data.newId
import mg.beef.app.feature.addplace.data.GpsLocator
import mg.beef.app.feature.addplace.domain.Fix
import mg.beef.app.feature.addplace.domain.Locator
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealDraftRepository
import mg.beef.app.feature.meal.domain.MealProblem
import mg.beef.app.feature.meal.domain.isAtPlace
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceRepository
import mg.beef.app.feature.place.domain.Spot

enum class RecordStep { CIRCUMSTANCES, DISHES, PROOF }

/** Ce que la recherche de position a donné. La position elle-même n'est ni affichée ni gardée. */
enum class PositionStatus { NOT_ASKED, SEARCHING, FAR, NOT_FOUND, REFUSED }

/** [here] sert seulement à proposer les lieux et les endroits les plus proches d'abord. */
@Immutable
data class RecordMealUiState(
    val draft: MealDraft? = null,
    val step: RecordStep = RecordStep.CIRCUMSTANCES,
    val problem: MealProblem? = null,
    val position: PositionStatus = PositionStatus.NOT_ASKED,
    val here: GeoPoint? = null,
    val spots: List<Spot> = emptyList(),
    val recordedId: String? = null
)

/** D'où part la saisie. [placeId] s'impose si [isChosen] ; sinon le lieu le plus proche passe devant lui. */
data class RecordStart(val placeId: String?, val isChosen: Boolean, val memberIds: Set<String>)

class RecordMealViewModel(
    private val drafts: MealDraftRepository,
    private val places: PlaceRepository,
    private val locator: Locator,
    private val now: () -> Long
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(RecordMealUiState())
    val uiState: StateFlow<RecordMealUiState> = mutableUiState.asStateFlow()
    private val oneWriteAtATime = Mutex()
    private var recording: Job? = null

    init {
        viewModelScope.launch { places.spots.collect { spots -> mutableUiState.update { it.copy(spots = spots) } } }
    }

    /** Reprend le brouillon s'il y en a un. [canLocate] : la position est déjà permise, on ne la demande pas ici. */
    fun start(start: RecordStart, canLocate: Boolean) {
        if (uiState.value.draft != null) return
        viewModelScope.launch {
            val kept = drafts.load()?.keepOnly(start.memberIds)
            val draft = when {
                kept == null -> newDraft(start.placeId)
                start.isChosen && start.placeId != null && kept.dishes.isEmpty() -> kept.at(start.placeId)
                else -> kept
            }
            mutableUiState.update { it.copy(draft = draft) }
            if (canLocate && draft.mode.acceptsPosition) locate(isPlaceProposed = kept == null && !start.isChosen)
        }
    }

    private suspend fun newDraft(placeId: String?) = MealDraft(newId(), drafts.selfId(), now(), placeId)

    /** Recommence un repas à zéro, au même lieu. */
    fun restart() {
        val old = uiState.value.draft ?: return
        viewModelScope.launch {
            oneWriteAtATime.withLock { drafts.discard(old) }
            val fresh = newDraft(old.placeId)
            mutableUiState.update { it.copy(draft = fresh, step = RecordStep.CIRCUMSTANCES, problem = null) }
        }
    }

    fun change(edit: (MealDraft) -> MealDraft) {
        mutableUiState.update { it.copy(draft = it.draft?.let(edit), problem = null) }
        viewModelScope.launch {
            // Écrit toujours le dernier état : deux appuis rapides ne se doublent pas dans le désordre.
            oneWriteAtATime.withLock {
                uiState.value.takeIf { it.recordedId == null }?.draft?.let { drafts.save(it) }
            }
        }
    }

    /** [isPlaceProposed] : le lieu le plus proche remplace celui proposé, si on y est. */
    fun locate(isPlaceProposed: Boolean = false) {
        mutableUiState.update { it.copy(position = PositionStatus.SEARCHING) }
        viewModelScope.launch {
            val fix = locator.locate()
            if (fix == null) {
                mutableUiState.update { it.copy(position = PositionStatus.NOT_FOUND) }
            } else {
                mutableUiState.update { it.copy(here = fix.position) }
                prove(fix, isPlaceProposed)
            }
        }
    }

    private suspend fun prove(fix: Fix, isPlaceProposed: Boolean) {
        val known = places.places.first()
        val nearest = known.minByOrNull { it.position.metersTo(fix.position) }
        val chosen = known.find { it.id == uiState.value.draft?.placeId }
        val candidate = if (isPlaceProposed && nearest?.isAround(fix) == true) nearest else chosen
        val isThere = candidate?.isAround(fix) == true
        mutableUiState.update { it.copy(position = if (isThere) PositionStatus.NOT_ASKED else PositionStatus.FAR) }
        if (isThere) change { it.at(candidate.id).copy(provenPlaceId = candidate.id) }
    }

    fun onPositionRefused() = mutableUiState.update { it.copy(position = PositionStatus.REFUSED) }

    fun back() = mutableUiState.update {
        it.copy(step = RecordStep.entries[(it.step.ordinal - 1).coerceAtLeast(0)], problem = null)
    }

    /** Passe à la suite, ou enregistre à la dernière étape. Le premier obstacle de l'étape s'affiche. */
    fun next() {
        val state = uiState.value
        val draft = state.draft ?: return
        val problem = when (state.step) {
            RecordStep.CIRCUMSTANCES -> draft.findCircumstanceProblem(now())
            RecordStep.DISHES -> draft.findDishProblem()
            RecordStep.PROOF -> draft.findProblem(now())
        }
        when {
            problem != null -> mutableUiState.update { it.copy(problem = problem) }
            state.step == RecordStep.PROOF -> record(draft)
            else -> mutableUiState.update { it.copy(step = RecordStep.entries[it.step.ordinal + 1], problem = null) }
        }
    }

    private fun record(draft: MealDraft) {
        if (recording != null) return
        recording = viewModelScope.launch {
            oneWriteAtATime.withLock {
                drafts.record(draft)
                mutableUiState.update { it.copy(recordedId = draft.id) }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as BeefApplication
                RecordMealViewModel(
                    drafts = application.services.mealDraftRepository,
                    places = application.services.placeRepository,
                    locator = GpsLocator(application),
                    now = System::currentTimeMillis
                )
            }
        }
    }
}

private fun Place.isAround(fix: Fix) = isAtPlace(fix.position, fix.accuracyMeters, position)

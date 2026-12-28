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
import kotlinx.serialization.Serializable
import mg.beef.app.BeefApplication
import mg.beef.app.core.data.newId
import mg.beef.app.feature.addplace.data.GpsLocator
import mg.beef.app.feature.addplace.domain.Fix
import mg.beef.app.feature.addplace.domain.Locator
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealDraftRepository
import mg.beef.app.feature.meal.domain.MealProblem
import mg.beef.app.feature.meal.domain.isAtPlace
import mg.beef.app.feature.order.domain.OrderRepository
import mg.beef.app.feature.order.domain.toMealDraft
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

/** Sortie que le repas va clore, et l'heure prévue. */
@Serializable
data class PlannedMeal(val outingId: String, val plannedAt: Long)

/**
 * D'où part la saisie. [placeId] s'impose si [isChosen] ; sinon le lieu le plus proche passe devant lui.
 * [orderId] est la commande qui vient d'être servie : elle remplit déjà le lieu, le mode, l'heure et l'attente.
 * [planned] est la sortie dont le repas prend le lieu et l'heure.
 */
data class RecordStart(
    val placeId: String?,
    val isChosen: Boolean,
    val memberIds: Set<String>,
    val orderId: String? = null,
    val planned: PlannedMeal? = null
) {
    /** Le brouillon d'une commande garde le lieu corrigé par la personne. */
    val imposedPlaceId: String? get() = placeId.takeIf { isChosen && orderId == null }

    /** Un repas déjà rempli dans un autre lieu n'est pas celui de la sortie : il continue sans la clore. */
    fun fill(draft: MealDraft, now: Long): MealDraft = when {
        planned == null -> draft

        draft.shares.isEmpty() ->
            draft.copy(outingId = planned.outingId, eatenAt = minOf(planned.plannedAt, now))

        placeId == null || placeId == draft.placeId -> draft.copy(outingId = planned.outingId)

        else -> draft
    }
}

class RecordMealViewModel(
    private val drafts: MealDraftRepository,
    private val places: PlaceRepository,
    private val orders: OrderRepository,
    private val locator: Locator,
    private val now: () -> Long
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(RecordMealUiState())
    val uiState: StateFlow<RecordMealUiState> = mutableUiState.asStateFlow()
    private val oneWriteAtATime = Mutex()
    private var recording: Job? = null
    private var start: RecordStart? = null

    /** Ouvrir la page ne commence pas un repas : rien n'est gardé avant la première saisie. */
    private var isStarted = false

    init {
        viewModelScope.launch { places.spots.collect { spots -> mutableUiState.update { it.copy(spots = spots) } } }
    }

    /** Reprend le brouillon s'il y en a un. [canLocate] : la position est déjà permise, on ne la demande pas ici. */
    fun start(start: RecordStart, canLocate: Boolean) {
        if (uiState.value.draft != null) return
        this.start = start
        viewModelScope.launch {
            val kept = drafts.load(start.orderId)?.keepOnly(start.memberIds)
            isStarted = kept != null
            val draft = when {
                kept == null -> newDraft(start.placeId, start.orderId)
                kept.shares.isEmpty() -> start.imposedPlaceId?.let(kept::at) ?: kept
                else -> kept
            }
            mutableUiState.update { it.copy(draft = start.fill(draft, now())) }
            if (canLocate && draft.mode.acceptsPosition) locate(isPlaceProposed = kept == null && !start.isChosen)
        }
    }

    private suspend fun newDraft(placeId: String?, orderId: String?): MealDraft =
        orderId?.let { orders.find(it) }?.toMealDraft(newId(), drafts.selfId())
            ?: MealDraft(newId(), drafts.selfId(), now(), placeId)

    /** Recommence un repas à zéro, au même lieu ou pour la même commande. */
    fun restart() {
        val old = uiState.value.draft ?: return
        viewModelScope.launch {
            oneWriteAtATime.withLock { drafts.discard(old) }
            isStarted = false
            val fresh = newDraft(old.placeId, old.orderId).let { start?.fill(it, now()) ?: it }
            mutableUiState.update { it.copy(draft = fresh, step = RecordStep.CIRCUMSTANCES, problem = null) }
        }
    }

    fun change(edit: (MealDraft) -> MealDraft) {
        isStarted = true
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
        val open = known.filterNot { it.isClosed || it.isHidden }
        val nearest = open.minByOrNull { it.position.metersTo(fix.position) }
        val chosen = known.find { it.id == uiState.value.draft?.placeId }
        val candidate = if (isPlaceProposed && nearest?.isAround(fix) == true) nearest else chosen
        val isThere = candidate?.isAround(fix) == true
        mutableUiState.update { it.copy(position = if (isThere) PositionStatus.NOT_ASKED else PositionStatus.FAR) }
        if (!isThere) return
        val proven = { draft: MealDraft -> draft.at(candidate.id).copy(provenPlaceId = candidate.id) }
        if (isStarted) change(proven) else mutableUiState.update { it.copy(draft = it.draft?.let(proven)) }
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
            RecordStep.DISHES -> null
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
                    orders = application.services.orderRepository,
                    locator = GpsLocator(application),
                    now = System::currentTimeMillis
                )
            }
        }
    }
}

private fun Place.isAround(fix: Fix) = isAtPlace(fix.position, fix.accuracyMeters, position)

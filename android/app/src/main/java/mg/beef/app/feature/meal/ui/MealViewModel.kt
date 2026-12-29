package mg.beef.app.feature.meal.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import mg.beef.app.BeefApplication
import mg.beef.app.feature.meal.domain.DishChoice
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.MealEditRepository
import mg.beef.app.feature.meal.domain.MealFacts
import mg.beef.app.feature.meal.domain.MealPhoto
import mg.beef.app.feature.meal.domain.MealRepository
import mg.beef.app.feature.meal.domain.Plate
import mg.beef.app.feature.meal.domain.RatingDraft
import mg.beef.app.feature.place.domain.Spot
import org.maplibre.android.style.expressions.Expression.get

/** [meal] nul après la lecture : le repas n'existe plus. */
data class MealUiState(val meal: Meal? = null, val isLoaded: Boolean = false, val spots: List<Spot> = emptyList())

class MealViewModel(
    private val mealId: String,
    private val repository: MealRepository,
    private val edits: MealEditRepository,
    spots: Flow<List<Spot>>
) : ViewModel() {
    private val oneWriteAtATime = Mutex()

    /** Lu avant le repas : la note s'ouvre avec ce qui avait été commencé. */
    var ratingDraft: RatingDraft? = null
        private set

    val uiState: StateFlow<MealUiState> = combine(
        repository.observe(mealId).onStart { ratingDraft = repository.ratingDraft(mealId) },
        spots.onStart {
            emit(emptyList())
        }
    ) { meal, known ->
        MealUiState(meal, isLoaded = true, known)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MealUiState())

    init {
        viewModelScope.launch { repository.refresh(mealId) }
    }

    fun rate(draft: RatingDraft) {
        val meal = uiState.value.meal?.takeIf(draft::isComplete) ?: return
        ratingDraft = null
        viewModelScope.launch { oneWriteAtATime.withLock { repository.rate(mealId, draft.toRating(meal)) } }
    }

    /** Garde la note à chaque changement. Fermer la page aussitôt après n'interrompt pas l'écriture. */
    fun keepRating(draft: RatingDraft) {
        val kept = draft.takeIf { it != RatingDraft.of(uiState.value.meal?.myRating) }
        ratingDraft = kept
        viewModelScope.launch {
            withContext(NonCancellable) {
                oneWriteAtATime.withLock { repository.keepRatingDraft(mealId, kept) }
            }
        }
    }

    fun addPhotos(photoIds: List<String>) {
        viewModelScope.launch { repository.addPhotos(mealId, photoIds) }
    }

    fun deletePhoto(photo: MealPhoto) {
        if (photo.authorId != uiState.value.meal?.selfId) return
        viewModelScope.launch { repository.deletePhoto(mealId, photo.id, photo.isSent) }
    }

    fun fillShare(personId: String, dishes: List<DishChoice>) {
        viewModelScope.launch { edits.fillShare(mealId, personId, dishes) }
    }

    /** « J'en ai mangé aussi » : je rejoins cette assiette, avec tous ceux qui en mangent. */
    fun joinPlate(plate: Plate) {
        val meal = uiState.value.meal ?: return
        val joined = plate.dish.toChoice().copy(sharedWith = plate.eaters.map { it.id })
        fillShare(meal.selfId, meal.myDishes.toChoices().filter { it.dishId != joined.dishId } + joined)
    }

    fun setPresence(isPresent: Boolean) {
        viewModelScope.launch { edits.setPresence(mealId, isPresent) }
    }

    fun correct(after: MealFacts) {
        val before = uiState.value.meal?.facts ?: return
        viewModelScope.launch { edits.correct(mealId, before, after) }
    }

    fun delete() {
        viewModelScope.launch { edits.delete(mealId) }
    }

    fun onRevealSeen() {
        viewModelScope.launch { repository.markRevealSeen(mealId) }
    }

    companion object {
        fun factory(mealId: String) = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                val spots = services.placeRepository.spots
                MealViewModel(mealId, services.mealRepository, services.mealEditRepository, spots)
            }
        }
    }
}

val Meal.facts: MealFacts get() = MealFacts(eatenAt.toMillis(), extras)

fun MealDish.toChoice() = DishChoice(id, sizeLabel, sharedWith)

fun List<MealDish>.toChoices(): List<DishChoice> = map { it.toChoice() }

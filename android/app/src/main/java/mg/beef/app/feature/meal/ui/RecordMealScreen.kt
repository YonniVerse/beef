package mg.beef.app.feature.meal.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.PageStep
import mg.beef.app.feature.addplace.data.LocationPermissions
import mg.beef.app.feature.addplace.data.canLocate
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.domain.MealProblem
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew

/** Ce qui se choisit dans une liste, par-dessus la saisie. */
enum class Picking { PLACE, SPOT }

/** Sorties de la saisie d'un repas. */
class RecordMealExits(
    val onClose: () -> Unit,
    val onRecorded: (String) -> Unit,
    val onAddDish: (placeId: String) -> Unit,
    val onAddPlace: (name: String) -> Unit = { }
)

/** Lieu ajouté pendant la saisie. [onTaken] : le repas l'a pris. */
class AddedPlace(val id: String, val onTaken: () -> Unit)

/** Où et avec qui, puis mes plats si je veux, puis la photo. */
@Composable
fun RecordMealScreen(
    start: RecordStart,
    places: List<Place>,
    crew: Crew,
    exits: RecordMealExits,
    viewModel: RecordMealViewModel = viewModel(factory = RecordMealViewModel.Factory),
    added: AddedPlace? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf<Picking?>(null) }
    LaunchedEffect(Unit) {
        viewModel.start(start, context.canLocate())
    }
    LaunchedEffect(uiState.recordedId) { uiState.recordedId?.let(exits.onRecorded) }
    val draft = uiState.draft ?: return
    LaunchedEffect(added?.id) {
        if (added == null) return@LaunchedEffect
        viewModel.change { it.at(added.id) }
        picking = null
        added.onTaken()
    }
    BackHandler(enabled = picking != null || uiState.step != RecordStep.CIRCUMSTANCES) {
        if (picking != null) picking = null else viewModel.back()
    }
    when (picking) {
        Picking.PLACE -> PlacePicker(places, uiState.here, { picking = null }, exits.onAddPlace) { id ->
            viewModel.change { it.at(id) }
            picking = null
        }

        Picking.SPOT -> SpotPicker(uiState.spots, uiState.here, onClose = { picking = null }) { id ->
            viewModel.change { it.copy(extras = it.extras.copy(spotId = id)) }
            picking = null
        }

        null -> RecordSteps(uiState, draft, places, crew, exits, viewModel, onPick = { picking = it })
    }
}

@Composable
private fun RecordSteps(
    uiState: RecordMealUiState,
    draft: MealDraft,
    places: List<Place>,
    crew: Crew,
    exits: RecordMealExits,
    viewModel: RecordMealViewModel,
    onPick: (Picking) -> Unit
) {
    val place = places.find { it.id == draft.placeId }
    PageFrame(
        title = null,
        onClose = { if (uiState.step == RecordStep.CIRCUMSTANCES) exits.onClose() else viewModel.back() },
        step = PageStep(uiState.step.ordinal + 1, RecordStep.entries.size),
        action = {
            uiState.problem?.let { ErrorMessage(stringResource(it.messageFor(draft.mode))) }
            BeefButton(uiState.step.actionText(draft), viewModel::next)
        }
    ) {
        when (uiState.step) {
            RecordStep.CIRCUMSTANCES -> {
                val spotName = uiState.spots.find { it.id == draft.extras.spotId }?.name
                val texts = CircumstanceTexts(place?.name, spotName)
                CircumstancesStep(draft, texts, crew, viewModel::change, onPick, viewModel::restart)
            }

            RecordStep.DISHES ->
                DishesStep(draft, place?.dishes.orEmpty(), crew, viewModel::change) {
                    place?.let { exits.onAddDish(it.id) }
                }

            RecordStep.PROOF -> ProofStep(draft, uiState.position, rememberLocate(viewModel), viewModel::change)
        }
    }
}

/** Demande la permission au moment où la personne choisit de prouver par sa position. */
@Composable
private fun rememberLocate(viewModel: RecordMealViewModel): () -> Unit {
    val context = LocalContext.current
    val request = rememberLauncherForActivityResult(RequestMultiplePermissions()) { answers ->
        if (answers.values.any { it }) viewModel.locate() else viewModel.onPositionRefused()
    }
    return { if (context.canLocate()) viewModel.locate() else request.launch(LocationPermissions) }
}

/** Chaque bouton dit ce qui vient après. Sans plat, on continue quand même : chacun peut choisir plus tard. */
@Composable
private fun RecordStep.actionText(draft: MealDraft): String = when (this) {
    RecordStep.CIRCUMSTANCES -> stringResource(R.string.record_choose_dishes)

    RecordStep.DISHES -> when (val count = draft.shareOf(draft.authorId).size) {
        0 -> stringResource(R.string.record_continue_empty)
        else -> pluralStringResource(R.plurals.record_continue_dishes, count, count)
    }

    RecordStep.PROOF -> stringResource(R.string.record_save)
}

fun MealProblem.messageFor(mode: MealMode): Int = when (this) {
    MealProblem.NO_PLACE -> R.string.error_meal_place
    MealProblem.IN_FUTURE -> R.string.error_meal_future
    MealProblem.NOT_ENOUGH_PEOPLE -> R.string.error_meal_people
    MealProblem.NO_PROOF -> if (mode.acceptsPosition) R.string.error_meal_proof else R.string.error_meal_photo
}

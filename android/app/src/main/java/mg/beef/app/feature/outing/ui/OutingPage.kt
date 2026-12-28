package mg.beef.app.feature.outing.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import mg.beef.app.R
import mg.beef.app.feature.crew.ui.ConfirmDialog
import mg.beef.app.feature.crew.ui.DialogChoice
import mg.beef.app.feature.outing.domain.OutingMoment
import mg.beef.app.feature.outing.domain.PlanStart
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew

/** [onRecordMeal] reçoit la sortie : son lieu et son heure remplissent déjà le repas. */
@Composable
fun OutingPage(
    outingId: String,
    places: List<Place>,
    crew: Crew,
    onClose: () -> Unit,
    onRecordMeal: (PlannedOuting) -> Unit,
    viewModel: OutingsViewModel = viewModel(factory = OutingsViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isChanging by rememberSaveable { mutableStateOf(false) }
    var isCancelling by rememberSaveable { mutableStateOf(false) }
    val outing = uiState.outings.find { it.id == outingId }
    // Annulée ici ou ailleurs, ou close par un repas.
    LaunchedEffect(uiState.isLoaded, outing == null) { if (uiState.isLoaded && outing == null) onClose() }
    if (outing == null) return
    val actions = OutingActions(
        onClose = onClose,
        onAnswer = { viewModel.answer(outing, it) },
        onChange = { isChanging = true },
        onCancel = { isCancelling = true },
        onRecordMeal = { onRecordMeal(outing) }
    )
    OutingScreen(outing, places.find { it.id == outing.placeId }, crew, LocalDate.now(), actions)
    if (isChanging) {
        val moment = OutingMoment(outing.plannedAt.toLocalDate(), outing.plannedAt.toLocalTime())
        val start = PlanStart(moment, outing.placeId, isChange = true)
        PlanOutingSheet(start, places, uiState.meals, { isChanging = false }) { at, placeId ->
            viewModel.change(outing, at, placeId)
            isChanging = false
        }
    }
    if (isCancelling) {
        CancelDialog(onKeep = { isCancelling = false }) {
            isCancelling = false
            viewModel.cancel(outing)
        }
    }
}

/** Garder est le choix mis en avant : annuler retire la sortie à toute la bande. */
@Composable
private fun CancelDialog(onKeep: () -> Unit, onCancel: () -> Unit) = ConfirmDialog(
    title = R.string.outing_cancel_title,
    reason = R.string.outing_cancel_reason,
    main = DialogChoice(R.string.outing_cancel_keep, onKeep),
    other = DialogChoice(R.string.outing_cancel_action, onCancel),
    onDismiss = onKeep
)

/** Proposer une sortie à un lieu déjà choisi, depuis une autre page. */
@Composable
fun ProposeOutingSheet(
    placeId: String,
    places: List<Place>,
    onClose: () -> Unit,
    viewModel: OutingsViewModel = viewModel(factory = OutingsViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PlanOutingSheet(PlanStart(OutingMoment(LocalDate.now()), placeId), places, uiState.meals, onClose) { at, chosenId ->
        viewModel.propose(at, chosenId)
        onClose()
    }
}

package mg.beef.app.feature.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.NoticeDialog
import mg.beef.app.feature.crew.ui.ArrivalMoment
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.InvitePanel
import mg.beef.app.feature.crew.ui.WaitingUiState
import mg.beef.app.feature.crew.ui.WaitingViewModel
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.SessionUiState

/** L'attente d'un pote, vue de l'accueil. [gate] ferme ce qui se fait à plusieurs. */
class Waiting(val crew: Crew, val uiState: WaitingUiState, val viewModel: WaitingViewModel, val gate: CrewGate)

@Composable
fun rememberWaiting(crew: Crew): Waiting {
    val viewModel: WaitingViewModel = viewModel(factory = WaitingViewModel.Factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isExplaining by rememberSaveable { mutableStateOf(false) }
    val gate = remember(crew) { CrewGate(crew) { isExplaining = true } }
    LaunchedEffect(crew.isReady) { if (crew.isReady) isExplaining = false }
    if (!crew.isReady) WatchArrivals(viewModel)
    if (isExplaining && !crew.isReady) {
        TooFewDialog(onDismiss = { isExplaining = false }) {
            isExplaining = false
            viewModel.invite()
        }
    }
    return Waiting(crew, uiState, viewModel, gate)
}

/** Regarde si quelqu'un arrive tant que l'écran est visible, et tout de suite au retour dans l'app. */
@Composable
fun WatchArrivals(viewModel: WaitingViewModel) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, viewModel) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.watch() }
    }
}

/** Dit pourquoi une action à plusieurs est fermée, et propose d'inviter. */
@Composable
fun TooFewDialog(onDismiss: () -> Unit, onInvite: () -> Unit) = NoticeDialog(
    title = stringResource(R.string.crew_too_small_title),
    reason = stringResource(R.string.crew_too_small_reason),
    onDismiss = onDismiss,
    dismissText = R.string.crew_too_small_later,
    action = DialogChoice(R.string.crew_invite_title, onInvite)
)

/** L'invitation, puis l'arrivée. [canCelebrate] : l'arrivée attend la fin d'une saisie, comme un refus. */
@Composable
fun WaitingLayers(waiting: Waiting, session: SessionUiState, crewActions: CrewActions, canCelebrate: Boolean) {
    val uiState = waiting.uiState
    val viewModel = waiting.viewModel
    if (uiState.isInviting && !waiting.crew.isReady) {
        var isClosing by remember { mutableStateOf(false) }
        BottomSheet(onDismiss = viewModel::explore, isClosing = isClosing) {
            InvitePanel(waiting.crew, session, uiState.sign, onExplore = { isClosing = true }, crewActions)
        }
    }
    AnimatedVisibility(
        visible = canCelebrate && uiState.hasArrival,
        enter = fadeIn(BeefMotion.fade()),
        exit = fadeOut(BeefMotion.fade())
    ) {
        // Gardés le temps de l'effacement, quand l'état n'a déjà plus personne à montrer.
        val arrived = remember { uiState.arrived }
        ArrivalMoment(arrived, waiting.crew, viewModel::onArrivalShown, viewModel::endArrival)
    }
}

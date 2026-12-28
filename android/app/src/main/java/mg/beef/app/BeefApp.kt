package mg.beef.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.CrewScreen
import mg.beef.app.feature.crew.ui.InvitePanel
import mg.beef.app.feature.map.ui.ClosedMapScreen
import mg.beef.app.feature.navigation.BeefNavigation
import mg.beef.app.feature.place.ui.PlacesViewModel
import mg.beef.app.feature.session.data.pickGoogleAccount
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.ui.SessionUiState
import mg.beef.app.feature.session.ui.SessionViewModel
import mg.beef.app.feature.signin.ui.SignInScreen

/**
 * L'état du compte et de la bande décide de l'écran : on ne revient pas en arrière dans ces étapes.
 * [invitedCode] vient d'un lien d'invitation.
 */
@Composable
fun BeefApp(invitedCode: String, viewModel: SessionViewModel = viewModel(factory = SessionViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    when (val session = uiState.session) {
        Session.Loading -> Box(Modifier.fillMaxSize().background(ColorPair.BODY.background))

        is Session.SignedOut -> {
            // Google s'affiche au-dessus de l'activité : le contexte de l'application ne suffit pas.
            val context = LocalContext.current
            SignInScreen(uiState, session.isExpired, onSignIn = { viewModel.signIn { pickGoogleAccount(context) } })
        }

        Session.WithoutCrew ->
            CrewScreen(
                uiState = uiState,
                onCreate = viewModel::createCrew,
                onJoin = viewModel::joinCrew,
                onSignOut = viewModel::signOut,
                invitedCode = invitedCode
            )

        is Session.InCrew -> if (session.crew.isReady) {
            BeefNavigation(session.crew, uiState, CrewActions(viewModel::leaveCrew, viewModel::signOut))
        } else {
            WaitingScreen(session.crew, uiState, viewModel::refreshCrew, viewModel::leaveCrew)
        }
    }
}

@Composable
private fun WaitingScreen(crew: Crew, uiState: SessionUiState, onRefresh: () -> Unit, onLeave: () -> Unit) {
    val placesViewModel: PlacesViewModel = viewModel(factory = PlacesViewModel.Factory)
    val placesState by placesViewModel.uiState.collectAsStateWithLifecycle()
    ClosedMapScreen(placesState) { InvitePanel(crew, uiState, onRefresh, onLeave, Modifier.navigationBarsPadding()) }
}

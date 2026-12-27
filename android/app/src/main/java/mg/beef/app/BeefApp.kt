package mg.beef.app

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.feature.crew.ui.CrewScreen
import mg.beef.app.feature.crew.ui.InvitePanel
import mg.beef.app.feature.map.ui.ClosedMapScreen
import mg.beef.app.feature.navigation.BeefNavigation
import mg.beef.app.feature.place.ui.PlacesViewModel
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.ui.SessionUiState
import mg.beef.app.feature.session.ui.SessionViewModel
import mg.beef.app.feature.signin.ui.SignInScreen

/** L'état du compte et de la bande décide de l'écran : on ne revient pas en arrière dans ces étapes. */
@Composable
fun BeefApp(viewModel: SessionViewModel = viewModel(factory = SessionViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    when (val session = uiState.session) {
        Session.SignedOut -> SignInScreen(uiState, viewModel::signIn)

        Session.WithoutCrew -> CrewScreen(uiState, viewModel::createCrew, viewModel::joinCrew)

        is Session.InCrew -> if (session.crew.isReady) {
            BeefNavigation(session.crew)
        } else {
            WaitingScreen(session.crew, uiState, viewModel::refreshCrew)
        }
    }
}

@Composable
private fun WaitingScreen(crew: Crew, uiState: SessionUiState, onRefresh: () -> Unit) {
    val placesViewModel: PlacesViewModel = viewModel(factory = PlacesViewModel.Factory)
    val placesState by placesViewModel.uiState.collectAsStateWithLifecycle()
    ClosedMapScreen(placesState) { InvitePanel(crew, uiState, onRefresh, Modifier.navigationBarsPadding()) }
}

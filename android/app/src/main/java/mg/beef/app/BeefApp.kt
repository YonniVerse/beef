package mg.beef.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.confirm
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.CrewScreen
import mg.beef.app.feature.crew.ui.InvitationNotice
import mg.beef.app.feature.crew.ui.UnfinishedEntryDialog
import mg.beef.app.feature.navigation.BeefNavigation
import mg.beef.app.feature.session.data.pickGoogleAccount
import mg.beef.app.feature.session.domain.Invitation
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState
import mg.beef.app.feature.session.ui.SessionViewModel
import mg.beef.app.feature.signin.ui.SignInScreen

/**
 * L'état du compte et de la bande décide de l'écran : on ne revient pas en arrière dans ces étapes.
 * [invitation] vient d'un lien d'invitation.
 */
@Composable
fun BeefApp(invitation: Invitation?, viewModel: SessionViewModel = viewModel(factory = SessionViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    var previousSession by remember { mutableStateOf(uiState.session) }
    LaunchedEffect(uiState.session) {
        val current = uiState.session
        val hasSignedIn = previousSession is Session.SignedOut && current is Session.WithoutCrew
        val hasCrew = previousSession !is Session.Loading && current is Session.InCrew
        if (previousSession::class != current::class && (hasSignedIn || hasCrew)) haptics.confirm()
        previousSession = current
    }
    AnimatedContent(
        targetState = uiState.session,
        contentKey = { it::class },
        transitionSpec = {
            when {
                initialState is Session.SignedOut && targetState is Session.WithoutCrew ->
                    enterCrewOverHome() togetherWith ExitTransition.None

                initialState !is Session.Loading && targetState is Session.InCrew ->
                    fadeIn(BeefMotion.surface()) togetherWith fadeOut(BeefMotion.surface())

                else -> EnterTransition.None togetherWith ExitTransition.None
            }
        },
        label = "SessionScreen"
    ) { session ->
        SessionScreen(session, uiState, invitation?.code?.displayed.orEmpty(), viewModel)
    }
    InvitationNotice(invitation, uiState.session)
}

private fun enterCrewOverHome() =
    if (BeefMotion.isAllowed()) slideInVertically(BeefMotion.surface()) { it } else fadeIn(BeefMotion.fade())

@Composable
private fun SessionScreen(session: Session, uiState: SessionUiState, invitedCode: String, viewModel: SessionViewModel) {
    val crewActions =
        CrewActions(
            viewModel::leaveCrew,
            viewModel::signOut,
            viewModel::deleteAccount,
            viewModel::dismissError,
            { name -> viewModel.updateCrew(SessionAction.RENAME_CREW, name) },
            { memberId -> viewModel.updateCrew(SessionAction.REMOVE_MEMBER, memberId) }
        )
    when (session) {
        Session.Loading -> Box(Modifier.fillMaxSize().background(ColorPair.BODY.background))

        is Session.SignedOut -> {
            // Google s'affiche au-dessus de l'activité : le contexte de l'application ne suffit pas.
            val context = LocalContext.current
            SignInScreen(
                uiState = uiState,
                isExpired = session.isExpired,
                onSignIn = { viewModel.signIn { pickGoogleAccount(context) } },
                isSignedIn = uiState.session !is Session.SignedOut
            )
            UnfinishedEntryDialog(
                uiState = uiState,
                action = SessionAction.SIGN_IN,
                onContinue = viewModel::signInAnyway,
                onKeep = viewModel::dismissError
            )
        }

        Session.WithoutCrew ->
            CrewScreen(
                uiState = uiState,
                onCreate = viewModel::createCrew,
                onJoin = viewModel::joinCrew,
                actions = crewActions,
                invitedCode = invitedCode
            )

        is Session.InCrew -> BeefNavigation(session.crew, uiState, crewActions)
    }
}

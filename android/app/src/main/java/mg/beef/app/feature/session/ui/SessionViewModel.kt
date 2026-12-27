package mg.beef.app.feature.session.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mg.beef.app.AppServices
import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.domain.SessionRepository
import mg.beef.app.feature.session.domain.SessionResult

enum class SessionAction { SIGN_IN, CREATE_CREW, JOIN_CREW, REFRESH_CREW }

/** Dernière action lancée : en cours si [error] est nul, refusée sinon. */
@Immutable
data class ActionStatus(val action: SessionAction, val error: SessionError? = null)

@Immutable
data class SessionUiState(val session: Session, val status: ActionStatus? = null) {
    val isBusy: Boolean get() = status != null && status.error == null

    fun isRunning(action: SessionAction): Boolean = isBusy && status?.action == action

    fun errorOf(action: SessionAction): SessionError? = status?.takeIf { it.action == action }?.error
}

class SessionViewModel(private val repository: SessionRepository) : ViewModel() {
    private val status = MutableStateFlow<ActionStatus?>(null)

    val uiState: StateFlow<SessionUiState> = combine(repository.session, status, ::SessionUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionUiState(repository.session.value))

    fun signIn() = launchAction(SessionAction.SIGN_IN) { repository.signInWithGoogle() }

    fun createCrew(typedName: String) = launchAction(SessionAction.CREATE_CREW) {
        CrewName.parse(typedName)?.let { repository.createCrew(it) }
            ?: SessionResult.Failed(SessionError.INVALID_CREW_NAME)
    }

    fun joinCrew(typedCode: String) = launchAction(SessionAction.JOIN_CREW) {
        InviteCode.parse(typedCode)?.let { repository.joinCrew(it) }
            ?: SessionResult.Failed(SessionError.INVALID_INVITE_CODE)
    }

    fun refreshCrew() = launchAction(SessionAction.REFRESH_CREW) { repository.refreshCrew() }

    // Une action à la fois : un double appui ne crée pas deux bandes.
    private fun launchAction(action: SessionAction, block: suspend () -> SessionResult) {
        if (status.value?.error == null && status.value != null) return
        status.value = ActionStatus(action)
        viewModelScope.launch {
            status.value = when (val result = block()) {
                SessionResult.Done -> null
                is SessionResult.Failed -> ActionStatus(action, result.error)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { SessionViewModel(AppServices.sessionRepository) } }
    }
}

package mg.beef.app.feature.session.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.domain.GoogleAnswer
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.domain.SessionRepository
import mg.beef.app.feature.session.domain.SessionResult

enum class SessionAction {
    SIGN_IN,
    SIGN_OUT,
    CREATE_CREW,
    JOIN_CREW,
    LEAVE_CREW,
    DELETE_ACCOUNT,
    RENAME_CREW,
    REMOVE_MEMBER
}

/** Dernière action lancée : en cours si [error] est nul, refusée sinon. */
@Immutable
data class ActionStatus(val action: SessionAction, val error: SessionError? = null)

/** [isAccountDeleted] : le compte vient d'être supprimé ici, et rien n'a été lancé depuis. */
@Immutable
data class SessionUiState(
    val session: Session,
    val status: ActionStatus? = null,
    val isAccountDeleted: Boolean = false
) {
    val isBusy: Boolean get() = status != null && status.error == null

    fun isRunning(action: SessionAction): Boolean = isBusy && status?.action == action

    fun errorOf(action: SessionAction): SessionError? = status?.takeIf { it.action == action }?.error
}

class SessionViewModel(private val repository: SessionRepository) : ViewModel() {
    private val status = MutableStateFlow<ActionStatus?>(null)
    private val isAccountDeleted = MutableStateFlow(false)

    /** En mémoire seulement, le temps de répondre à la question. */
    private var heldBackToken: String? = null

    val uiState: StateFlow<SessionUiState> = combine(repository.session, status, isAccountDeleted, ::SessionUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionUiState(Session.Loading))

    /** Fermer l'écran de Google n'est pas une erreur : on revient simplement à la connexion. */
    fun signIn(pickAccount: suspend () -> GoogleAnswer) = launchAction(SessionAction.SIGN_IN) {
        when (val answer = pickAccount()) {
            is GoogleAnswer.Chosen -> repository.signIn(answer.idToken).also { result ->
                val isHeldBack = result == SessionResult.Failed(SessionError.UNFINISHED_ENTRY)
                heldBackToken = answer.idToken.takeIf { isHeldBack }
            }

            GoogleAnswer.Cancelled -> SessionResult.Done

            is GoogleAnswer.Failed -> SessionResult.Failed(answer.error)
        }
    }

    /** La personne accepte de perdre la note de l'autre compte. Google ne lui redemande pas de choisir. */
    fun signInAnyway() {
        val idToken = heldBackToken ?: return
        heldBackToken = null
        launchAction(SessionAction.SIGN_IN) { repository.signIn(idToken, losesUnfinished = true) }
    }

    fun signOut(losesUnfinished: Boolean = false) =
        launchAction(SessionAction.SIGN_OUT) { repository.signOut(losesUnfinished) }

    fun createCrew(typedName: String) = launchAction(SessionAction.CREATE_CREW) {
        CrewName.parse(typedName)?.let { repository.createCrew(it) }
            ?: SessionResult.Failed(SessionError.INVALID_CREW_NAME)
    }

    fun joinCrew(typedCode: String) = launchAction(SessionAction.JOIN_CREW) {
        InviteCode.parse(typedCode)?.let { repository.joinCrew(it) }
            ?: SessionResult.Failed(SessionError.INVALID_INVITE_CODE)
    }

    fun updateCrew(action: SessionAction, value: String) = launchAction(action) {
        when (action) {
            SessionAction.RENAME_CREW -> CrewName.parse(value)?.let { repository.renameCrew(it) }
                ?: SessionResult.Failed(SessionError.INVALID_CREW_NAME)

            SessionAction.REMOVE_MEMBER -> repository.removeCrewMember(value)

            else -> error("Action de groupe inattendue")
        }
    }

    fun leaveCrew(losesUnfinished: Boolean = false) =
        launchAction(SessionAction.LEAVE_CREW) { repository.leaveCrew(losesUnfinished) }

    fun deleteAccount(losesUnfinished: Boolean = false) =
        launchAction(SessionAction.DELETE_ACCOUNT) { repository.deleteAccount(losesUnfinished) }

    /** La personne a lu l'erreur et renonce. */
    fun dismissError() {
        heldBackToken = null
        status.update { if (it?.error == null) it else null }
    }

    // Une action à la fois : un double appui ne crée pas deux bandes.
    private fun launchAction(action: SessionAction, block: suspend () -> SessionResult) {
        if (status.value?.error == null && status.value != null) return
        status.value = ActionStatus(action)
        isAccountDeleted.value = false
        viewModelScope.launch {
            val result = block()
            isAccountDeleted.value = action == SessionAction.DELETE_ACCOUNT && result == SessionResult.Done
            status.value = when (result) {
                SessionResult.Done -> null
                is SessionResult.Failed -> ActionStatus(action, result.error)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SessionViewModel((this[APPLICATION_KEY] as BeefApplication).services.sessionRepository) }
        }
    }
}

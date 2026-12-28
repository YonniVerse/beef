package mg.beef.app.feature.crew.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import mg.beef.app.BeefApplication
import mg.beef.app.feature.crew.domain.WaitingMemory
import mg.beef.app.feature.crew.domain.pauseAfter
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.domain.SessionRepository
import mg.beef.app.feature.session.domain.SessionResult

/** Un réseau qui va et vient ne provoque pas de rafale. */
private val NetworkSettling = 1.seconds

enum class WaitingSign { WAITING, OFFLINE, SERVICE_DOWN }

/** [isInviting] : l'invitation est ouverte. [arrived] : ceux dont l'arrivée reste à montrer. */
@Immutable
data class WaitingUiState(
    val isInviting: Boolean = false,
    val sign: WaitingSign = WaitingSign.WAITING,
    val arrived: List<CrewMember> = emptyList()
) {
    val hasArrival: Boolean get() = arrived.isNotEmpty()
}

/** Une bande d'une seule personne attend un pote. */
class WaitingViewModel(
    private val repository: SessionRepository,
    private val memory: WaitingMemory,
    private val isOnline: Flow<Boolean>
) : ViewModel() {
    private val mutableState = MutableStateFlow(WaitingUiState())
    val uiState: StateFlow<WaitingUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch { repository.session.collect { follow((it as? Session.InCrew)?.crew) } }
    }

    private fun follow(crew: Crew?) = mutableState.update { state ->
        when {
            crew == null -> WaitingUiState()

            !crew.isReady -> {
                memory.waitedCrewId = crew.id
                state.copy(isInviting = memory.exploredCrewId != crew.id, arrived = emptyList())
            }

            memory.waitedCrewId == crew.id ->
                state.copy(isInviting = false, arrived = crew.members.filter { it.id != crew.selfId })

            else -> state.copy(isInviting = false)
        }
    }

    /** Regarde jusqu'à être interrompu, un appel après l'autre. À lancer tant que l'écran est visible. */
    suspend fun watch() {
        var checks = 0
        var failures = 0
        while (true) {
            val error = (repository.refreshCrew() as? SessionResult.Failed)?.error
            checks++
            failures = if (error == null) 0 else failures + 1
            mutableState.update { it.copy(sign = error.toSign()) }
            pause(pauseAfter(checks, failures), endsWithNetwork = error == SessionError.OFFLINE)
        }
    }

    private suspend fun pause(duration: Duration, endsWithNetwork: Boolean) {
        if (!endsWithNetwork) return delay(duration)
        delay(NetworkSettling)
        withTimeoutOrNull(duration) { isOnline.first { it } }
    }

    fun explore() {
        memory.exploredCrewId = memory.waitedCrewId
        mutableState.update { it.copy(isInviting = false) }
    }

    fun invite() {
        memory.exploredCrewId = null
        mutableState.update { it.copy(isInviting = true) }
    }

    /** Dès le début du moment : fermer l'app en plein milieu ne le fait pas revenir. */
    fun onArrivalShown() {
        memory.waitedCrewId = null
    }

    fun endArrival() = mutableState.update { it.copy(arrived = emptyList()) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                WaitingViewModel(services.sessionRepository, services.waitingMemory, services.network.isOnlineNow)
            }
        }
    }
}

/** Le reste se règle seul, ou change d'écran : la ligne n'a pas à inquiéter. */
private fun SessionError?.toSign() = when (this) {
    SessionError.OFFLINE -> WaitingSign.OFFLINE
    SessionError.SERVICE_UNAVAILABLE -> WaitingSign.SERVICE_DOWN
    else -> WaitingSign.WAITING
}

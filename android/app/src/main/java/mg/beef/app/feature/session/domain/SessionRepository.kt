package mg.beef.app.feature.session.domain

import kotlinx.coroutines.flow.StateFlow

sealed interface Session {
    data object SignedOut : Session

    data object WithoutCrew : Session

    data class InCrew(val crew: Crew) : Session
}

enum class SessionError {
    OFFLINE,
    SERVICE_UNAVAILABLE,
    SIGN_IN_REFUSED,
    INVALID_CREW_NAME,
    INVALID_INVITE_CODE,
    UNKNOWN_INVITE_CODE,
    ALREADY_IN_CREW,
    TOO_MANY_ATTEMPTS
}

sealed interface SessionResult {
    data object Done : SessionResult

    data class Failed(val error: SessionError) : SessionResult
}

/** Compte et bande. Une action réussie met [session] à jour avant de rendre [SessionResult.Done]. */
interface SessionRepository {
    val session: StateFlow<Session>

    suspend fun signInWithGoogle(): SessionResult

    suspend fun createCrew(name: CrewName): SessionResult

    suspend fun joinCrew(code: InviteCode): SessionResult

    suspend fun refreshCrew(): SessionResult
}

package mg.beef.app.feature.session.domain

import kotlinx.coroutines.flow.Flow

sealed interface Session {
    /** Le temps de lire le téléphone, à l'ouverture. */
    data object Loading : Session

    /** [isExpired] : le serveur a fermé la session, mais les données et les saisies en attente sont toujours là. */
    data class SignedOut(val isExpired: Boolean = false) : Session

    data object WithoutCrew : Session

    data class InCrew(val crew: Crew) : Session
}

enum class SessionError {
    OFFLINE,
    SERVICE_UNAVAILABLE,
    SIGN_IN_NOT_CONFIGURED,
    NO_GOOGLE_ACCOUNT,
    SIGN_IN_REFUSED,
    OTHER_ACCOUNT_PENDING,
    ENTRIES_PENDING,
    UNFINISHED_RATING,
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

/** Réponse de l'écran de choix de compte de Google. */
sealed interface GoogleAnswer {
    data class Chosen(val idToken: String) : GoogleAnswer

    data object Cancelled : GoogleAnswer

    data class Failed(val error: SessionError) : GoogleAnswer
}

/** Compte et bande. Une action réussie est écrite sur le téléphone, d'où [session] la relit. */
interface SessionRepository {
    val session: Flow<Session>

    suspend fun signIn(idToken: String): SessionResult

    /**
     * Refusée tant que des saisies attendent : elles seraient perdues. Une note incomplète ne partira jamais seule :
     * elle retient aussi la déconnexion, sauf si la personne accepte de la perdre avec [losesRatings].
     */
    suspend fun signOut(losesRatings: Boolean = false): SessionResult

    suspend fun createCrew(name: CrewName): SessionResult

    suspend fun joinCrew(code: InviteCode): SessionResult

    suspend fun refreshCrew(): SessionResult

    /** Envoie d'abord ce qui attend ; refusé si le réseau manque pour le faire, ou pour une note incomplète. */
    suspend fun leaveCrew(losesRatings: Boolean = false): SessionResult
}

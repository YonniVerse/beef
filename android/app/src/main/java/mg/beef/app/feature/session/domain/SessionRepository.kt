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
    UNFINISHED_ENTRY,
    INVALID_CREW_NAME,
    INVALID_INVITE_CODE,
    UNKNOWN_INVITE_CODE,
    ALREADY_IN_CREW,
    NOT_CREW_CREATOR,
    CANNOT_REMOVE_SELF,
    CREW_MEMBER_NOT_FOUND,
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

    /** La note ou le repas commencé par un autre compte retient la connexion, sauf si la personne accepte sa perte. */
    suspend fun signIn(idToken: String, losesUnfinished: Boolean = false): SessionResult

    /**
     * Refusée tant que des saisies attendent : elles seraient perdues. Une note ou un repas commencé ne partira jamais
     * seul : il retient aussi la déconnexion, sauf si la personne accepte de le perdre avec [losesUnfinished].
     */
    suspend fun signOut(losesUnfinished: Boolean = false): SessionResult

    suspend fun createCrew(name: CrewName): SessionResult

    suspend fun joinCrew(code: InviteCode): SessionResult

    suspend fun renameCrew(name: CrewName): SessionResult

    suspend fun removeCrewMember(memberId: String): SessionResult

    /** Relit la bande. Peut se répéter : sans changement, rien d'autre n'est demandé au serveur. */
    suspend fun refreshCrew(): SessionResult

    /** Envoie d'abord ce qui attend ; refusé si le réseau manque pour le faire, ou pour une saisie commencée. */
    suspend fun leaveCrew(losesUnfinished: Boolean = false): SessionResult

    /** Mêmes gardes que [leaveCrew]. Le nom et les photos s'effacent chez le serveur, puis tout ici. */
    suspend fun deleteAccount(losesUnfinished: Boolean = false): SessionResult
}

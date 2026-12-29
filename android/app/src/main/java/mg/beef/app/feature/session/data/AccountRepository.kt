package mg.beef.app.feature.session.data

import kotlinx.coroutines.flow.Flow
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefApi
import mg.beef.app.core.data.api.CrewPayload
import mg.beef.app.core.data.api.NewCrewPayload
import mg.beef.app.core.data.api.Outage
import mg.beef.app.core.data.api.SessionPayload
import mg.beef.app.core.data.database.CrewWithMembers
import mg.beef.app.core.data.newId
import mg.beef.app.core.data.session.TokenStore
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.domain.SessionRepository
import mg.beef.app.feature.session.domain.SessionResult

private const val NO_CREW = "no_crew"

class AccountRepository(
    private val api: BeefApi,
    private val tokens: TokenStore,
    private val store: AccountStore,
    private val scheduler: SyncScheduler,
    private val sendPending: suspend () -> Unit,
    private val forgetGoogleAccount: suspend () -> Unit
) : SessionRepository {
    override val session: Flow<Session> = store.observe(tokens.token)
    private val sessionServices = SessionServices(api, tokens, store, scheduler)

    // Une création sans réponse a pu réussir : la rejouer avec le même identifiant ne crée pas de deuxième bande.
    private var draft: NewCrewPayload? = null

    /** Une suppression sans réponse a pu réussir : la demande suivante trouve alors une session fermée. */
    private var isDeletionUncertain = false

    override suspend fun signIn(idToken: String, losesUnfinished: Boolean): SessionResult = when (
        val result = api.signIn(idToken)
    ) {
        is ApiResult.Success -> openSession(result.value, losesUnfinished)
        is ApiResult.Refused, ApiResult.Unauthenticated -> failed(SessionError.SIGN_IN_REFUSED)
        is ApiResult.Unavailable -> failed(result.outage.toError())
    }

    /** La bande est lue avant d'ouvrir la session, pour ne pas montrer à tort l'écran de création. */
    suspend fun openSession(opened: SessionPayload, losesUnfinished: Boolean = false): SessionResult {
        val result = api.currentCrew(opened.token)
        return when {
            result is ApiResult.Success -> keepSession(
                opened,
                result.value.toRows(),
                losesUnfinished,
                sessionServices
            )

            result.saysNoCrew() -> keepSession(opened, crew = null, losesUnfinished, sessionServices)

            else -> result.toFailure()
        }
    }

    override suspend fun signOut(losesUnfinished: Boolean): SessionResult {
        store.refusalToLeave(losesUnfinished)?.let {
            if (it == SessionError.ENTRIES_PENDING) scheduler.request()
            return failed(it)
        }
        scheduler.cancel()
        tokens.current()?.let {
            // Sans réponse, la session reste ouverte côté serveur et s'y ferme seule après 90 jours.
            api.closeSession(it)
            tokens.forget(it)
        }
        val isClosed = store.close()
        if (isClosed) forgetGoogleAccount()
        return if (isClosed) SessionResult.Done else failed(SessionError.ENTRIES_PENDING)
    }

    override suspend fun createCrew(name: CrewName): SessionResult {
        val crew = draft?.takeIf { it.name == name.value } ?: NewCrewPayload(newId(), name.value).also { draft = it }
        return saveCrew(api.createCrew(crew), store, scheduler)
    }

    override suspend fun joinCrew(code: InviteCode): SessionResult =
        saveCrew(api.joinCrew(code.value), store, scheduler)

    override suspend fun renameCrew(name: CrewName): SessionResult =
        saveCrew(api.renameCrew(name.value), store, scheduler)

    override suspend fun removeCrewMember(memberId: String): SessionResult {
        val result = api.removeCrewMember(memberId)
        if (result !is ApiResult.Success) return result.toFailure()
        // Le retrait est fait : si la relecture échoue, la synchronisation apportera la liste et le nouveau code.
        if (refreshCrew() != SessionResult.Done) scheduler.request()
        return SessionResult.Done
    }

    override suspend fun refreshCrew(): SessionResult {
        val askedId = store.currentCrewId()
        val result = api.currentCrew()
        val crew = when {
            result is ApiResult.Success -> result.value.toRows()
            result.saysNoCrew() -> null
            else -> return result.toFailure()
        }
        if (store.updateCrew(askedId, crew)) scheduler.request()
        return SessionResult.Done
    }

    override suspend fun leaveCrew(losesUnfinished: Boolean): SessionResult {
        if (store.hasPendingEntries()) sendPending()
        store.refusalToLeave(losesUnfinished)?.let { return failed(it) }
        val result = api.leaveCrew()
        if (result is ApiResult.Success) {
            store.leaveCrew()
            scheduler.request()
        }
        return result.toSessionResult()
    }

    override suspend fun deleteAccount(losesUnfinished: Boolean): SessionResult {
        if (store.hasPendingEntries()) sendPending()
        store.refusalToLeave(losesUnfinished)?.let { return failed(it) }
        val result = api.deleteAccount()
        val isAlreadyDone = isDeletionUncertain && result is ApiResult.Unauthenticated
        isDeletionUncertain = result is ApiResult.Unavailable
        val isDeleted = result is ApiResult.Success || isAlreadyDone
        if (isDeleted) {
            scheduler.cancel()
            tokens.current()?.let { tokens.forget(it) }
            store.erase()
            forgetGoogleAccount()
        }
        return if (isDeleted) SessionResult.Done else result.toFailure()
    }
}

private suspend fun saveCrew(
    result: ApiResult<CrewPayload>,
    store: AccountStore,
    scheduler: SyncScheduler
): SessionResult {
    if (result !is ApiResult.Success) return result.toFailure()
    store.saveCrew(result.value.toRows())
    scheduler.request()
    return SessionResult.Done
}

private suspend fun keepSession(
    opened: SessionPayload,
    crew: CrewWithMembers?,
    losesUnfinished: Boolean,
    services: SessionServices
): SessionResult {
    val refusal = services.store.open(opened.user.id, crew, losesUnfinished)
    if (refusal != null) {
        services.api.closeSession(opened.token)
        return failed(refusal)
    }
    services.tokens.save(opened.token)
    services.scheduler.request()
    return SessionResult.Done
}

private data class SessionServices(
    val api: BeefApi,
    val tokens: TokenStore,
    val store: AccountStore,
    val scheduler: SyncScheduler
)

private fun ApiResult<*>.saysNoCrew() = this is ApiResult.Refused && code == NO_CREW

private fun ApiResult<*>.toSessionResult() = if (this is ApiResult.Success) SessionResult.Done else toFailure()

private fun failed(error: SessionError) = SessionResult.Failed(error)

private fun ApiResult<*>.toFailure(): SessionResult.Failed = failed(
    when (this) {
        is ApiResult.Unavailable -> outage.toError()

        is ApiResult.Refused -> when (code) {
            "invalid_invite_code" -> SessionError.UNKNOWN_INVITE_CODE
            "already_in_crew" -> SessionError.ALREADY_IN_CREW
            "not_crew_creator" -> SessionError.NOT_CREW_CREATOR
            "cannot_remove_self" -> SessionError.CANNOT_REMOVE_SELF
            "crew_member_not_found" -> SessionError.CREW_MEMBER_NOT_FOUND
            else -> SessionError.SERVICE_UNAVAILABLE
        }

        // L'écran de connexion prend la suite de lui-même.
        ApiResult.Unauthenticated -> SessionError.SIGN_IN_REFUSED

        is ApiResult.Success -> error("Une réussite n'est pas un échec")
    }
)

private fun Outage.toError() = when (this) {
    Outage.OFFLINE -> SessionError.OFFLINE
    Outage.SERVER -> SessionError.SERVICE_UNAVAILABLE
    Outage.THROTTLED -> SessionError.TOO_MANY_ATTEMPTS
}

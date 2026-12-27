package mg.beef.app

import android.content.res.Configuration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import mg.beef.app.feature.outing.domain.OutingRepository
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.domain.SessionRepository
import mg.beef.app.feature.session.domain.SessionResult

/** Services de la version publiée. Le serveur n'est pas encore branché : la connexion le dit au lieu de faire semblant. */
object AppServices {
    val sessionRepository: SessionRepository = DisconnectedSessionRepository()
    val outingRepository = OutingRepository { flowOf(emptyList()) }

    fun completePlaces(places: List<Place>): List<Place> = places

    fun displayOverride(): Configuration? = null
}

private class DisconnectedSessionRepository : SessionRepository {
    override val session = MutableStateFlow<Session>(Session.SignedOut)
    private val unavailable = SessionResult.Failed(SessionError.SERVICE_UNAVAILABLE)

    override suspend fun signInWithGoogle() = unavailable

    override suspend fun createCrew(name: CrewName) = unavailable

    override suspend fun joinCrew(code: InviteCode) = unavailable

    override suspend fun refreshCrew() = unavailable
}

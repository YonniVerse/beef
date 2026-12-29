package mg.beef.app.feature.crew

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import mg.beef.app.feature.crew.domain.WaitingMemory
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionRepository
import mg.beef.app.feature.session.domain.SessionResult

private val ana = CrewMember("ana", "Ana")
val aloneCrew = Crew("c1", "Les gourmands", checkNotNull(InviteCode.parse("BEEF2345")), false, listOf(ana), "ana")

fun crewWith(vararg names: String) =
    aloneCrew.copy(isReady = true, members = listOf(ana) + names.map { CrewMember(it.lowercase(), it) })

class FakeMemory(override var waitedCrewId: String? = null, override var exploredCrewId: String? = null) : WaitingMemory

/** Un serveur qui répond en [answerMillis] et compte les appels menés en même temps. */
class WaitingServer(private val answerMillis: Long = 0) : SessionRepository {
    override val session = MutableStateFlow<Session>(Session.InCrew(aloneCrew))
    var result: SessionResult = SessionResult.Done
    var checkCount = 0
    var mostAtOnce = 0
    private var running = 0

    override suspend fun refreshCrew(): SessionResult {
        checkCount++
        running++
        mostAtOnce = maxOf(mostAtOnce, running)
        try {
            delay(answerMillis)
        } finally {
            running--
        }
        return result
    }

    override suspend fun signIn(idToken: String, losesUnfinished: Boolean) = SessionResult.Done

    override suspend fun signOut(losesUnfinished: Boolean) = SessionResult.Done

    override suspend fun createCrew(name: CrewName) = SessionResult.Done

    override suspend fun joinCrew(code: InviteCode) = SessionResult.Done

    override suspend fun renameCrew(name: CrewName) = SessionResult.Done

    override suspend fun removeCrewMember(memberId: String) = SessionResult.Done

    override suspend fun leaveCrew(losesUnfinished: Boolean) = SessionResult.Done

    override suspend fun deleteAccount(losesUnfinished: Boolean) = SessionResult.Done
}

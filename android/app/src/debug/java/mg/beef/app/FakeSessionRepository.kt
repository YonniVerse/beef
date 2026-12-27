package mg.beef.app

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.domain.SessionRepository
import mg.beef.app.feature.session.domain.SessionResult

enum class FakeStage { SIGNED_OUT, WITHOUT_CREW, WAITING, READY }

enum class FakeNetwork { NORMAL, SLOW, OFFLINE, DOWN }

/** Suit les règles de `backend/openapi.yaml`, sans réseau. Toutes les données sont des exemples. */
class FakeSessionRepository : SessionRepository {
    override val session = MutableStateFlow<Session>(Session.SignedOut)
    private var network = FakeNetwork.NORMAL
    private val knownCode = checkNotNull(InviteCode.parse("BEEF2345"))

    fun start(stage: FakeStage, network: FakeNetwork) {
        this.network = network
        session.value = when (stage) {
            FakeStage.SIGNED_OUT -> Session.SignedOut
            FakeStage.WITHOUT_CREW -> Session.WithoutCrew
            FakeStage.WAITING -> crewOf("Bande d'exemple", ExampleT)
            FakeStage.READY -> crewOf("Bande d'exemple", ExampleT, ExampleA, ExampleB)
        }
    }

    override suspend fun signInWithGoogle() = answer { move(Session.WithoutCrew) }

    override suspend fun createCrew(name: CrewName) = answer { move(crewOf(name.value, ExampleT)) }

    override suspend fun joinCrew(code: InviteCode) = answer {
        if (code == knownCode) {
            move(crewOf("Bande d'exemple", ExampleA, ExampleT))
        } else {
            SessionResult.Failed(SessionError.UNKNOWN_INVITE_CODE)
        }
    }

    /** Un deuxième membre arrive à la première vérification. */
    override suspend fun refreshCrew() = answer {
        val crew = (session.value as? Session.InCrew)?.crew
        if (crew == null) SessionResult.Done else move(crewOf(crew.name, ExampleT, ExampleA))
    }

    private suspend fun answer(onReached: () -> SessionResult): SessionResult = when (network) {
        FakeNetwork.SLOW -> awaitCancellation()

        FakeNetwork.OFFLINE -> SessionResult.Failed(SessionError.OFFLINE)

        FakeNetwork.DOWN -> SessionResult.Failed(SessionError.SERVICE_UNAVAILABLE)

        FakeNetwork.NORMAL -> {
            delay(ANSWER_MILLIS)
            onReached()
        }
    }

    private fun move(next: Session): SessionResult {
        session.value = next
        return SessionResult.Done
    }

    private fun crewOf(name: String, vararg members: CrewMember) =
        Session.InCrew(Crew("1", name, knownCode, isReady = members.size >= 2, members = members.toList()))

    private companion object {
        const val ANSWER_MILLIS = 600L
    }
}

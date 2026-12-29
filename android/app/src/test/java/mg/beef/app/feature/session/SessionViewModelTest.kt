package mg.beef.app.feature.session

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.domain.GoogleAnswer
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.domain.SessionRepository
import mg.beef.app.feature.session.domain.SessionResult
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {
    private val repository = ControlledRepository()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `la connexion est en cours jusqu'à la réponse`() {
        val viewModel = SessionViewModel(repository)

        viewModel.signIn { GoogleAnswer.Chosen("jeton") }
        assertTrue(viewModel.uiState.value.isRunning(SessionAction.SIGN_IN))

        repository.answer.complete(SessionResult.Done)
        assertFalse(viewModel.uiState.value.isBusy)
    }

    @Test
    fun `fermer l'écran de Google n'est pas une erreur, un compte refusé en est une`() {
        val viewModel = SessionViewModel(repository)

        viewModel.signIn { GoogleAnswer.Cancelled }
        assertNull(viewModel.uiState.value.status)

        viewModel.signIn { GoogleAnswer.Failed(SessionError.SIGN_IN_NOT_CONFIGURED) }
        assertEquals(SessionError.SIGN_IN_NOT_CONFIGURED, viewModel.uiState.value.errorOf(SessionAction.SIGN_IN))
        assertEquals(0, repository.callCount)
    }

    @Test
    fun `un double appui n'envoie qu'une demande`() {
        val viewModel = SessionViewModel(repository)

        viewModel.createCrew("Bande")
        viewModel.createCrew("Bande")

        assertEquals(1, repository.callCount)
    }

    @Test
    fun `une erreur s'affiche sous l'action concernée, puis on peut réessayer`() {
        val viewModel = SessionViewModel(repository)
        repository.answer.complete(SessionResult.Failed(SessionError.OFFLINE))

        viewModel.joinCrew("BEEF2345")

        assertEquals(SessionError.OFFLINE, viewModel.uiState.value.errorOf(SessionAction.JOIN_CREW))
        assertNull(viewModel.uiState.value.errorOf(SessionAction.CREATE_CREW))
        viewModel.joinCrew("BEEF2345")
        assertEquals(2, repository.callCount)
    }

    @Test
    fun `une saisie invalide ne part pas au serveur`() {
        val viewModel = SessionViewModel(repository)

        viewModel.joinCrew("BEEF")
        assertEquals(SessionError.INVALID_INVITE_CODE, viewModel.uiState.value.errorOf(SessionAction.JOIN_CREW))

        viewModel.createCrew(" ")
        assertEquals(SessionError.INVALID_CREW_NAME, viewModel.uiState.value.errorOf(SessionAction.CREATE_CREW))
        assertEquals(0, repository.callCount)
    }

    @Test
    fun `renommer et retirer un ami attendent une seule réponse réseau`() {
        val viewModel = SessionViewModel(repository)

        viewModel.updateCrew(SessionAction.RENAME_CREW, "Nouveau groupe")
        viewModel.updateCrew(SessionAction.RENAME_CREW, "Nouveau groupe")
        assertTrue(viewModel.uiState.value.isRunning(SessionAction.RENAME_CREW))
        assertEquals(1, repository.callCount)

        repository.answer.complete(SessionResult.Done)
        repository.answer = CompletableDeferred()
        viewModel.updateCrew(SessionAction.REMOVE_MEMBER, "ben")
        assertTrue(viewModel.uiState.value.isRunning(SessionAction.REMOVE_MEMBER))
        assertEquals(2, repository.callCount)
    }

    @Test
    fun `une suppression réussie se dit, jusqu'à l'action suivante`() {
        val viewModel = SessionViewModel(repository)
        viewModel.deleteAccount()
        assertFalse(viewModel.uiState.value.isAccountDeleted)

        repository.answer.complete(SessionResult.Done)
        assertTrue(viewModel.uiState.value.isAccountDeleted)

        viewModel.signIn { GoogleAnswer.Cancelled }
        assertFalse(viewModel.uiState.value.isAccountDeleted)
    }

    @Test
    fun `une note incomplète se garde en renonçant, ou se perd en confirmant`() {
        val viewModel = SessionViewModel(repository)
        repository.answer.complete(SessionResult.Failed(SessionError.UNFINISHED_ENTRY))

        viewModel.signOut()
        assertEquals(SessionError.UNFINISHED_ENTRY, viewModel.uiState.value.errorOf(SessionAction.SIGN_OUT))
        viewModel.dismissError()
        assertNull(viewModel.uiState.value.status)

        viewModel.signOut(losesUnfinished = true)
        assertEquals(listOf(false, true), repository.acceptedLosses)
    }

    @Test
    fun `la note d'un autre compte retient la connexion, sans redemander le compte ensuite`() {
        val viewModel = SessionViewModel(repository)
        repository.answer.complete(SessionResult.Failed(SessionError.UNFINISHED_ENTRY))
        viewModel.signIn { GoogleAnswer.Chosen("jeton") }
        viewModel.signInAnyway()

        assertEquals(listOf("jeton" to false, "jeton" to true), repository.signIns)

        viewModel.signIn { GoogleAnswer.Chosen("jeton") }
        viewModel.dismissError()
        viewModel.signInAnyway()
        assertEquals(3, repository.callCount)
    }
}

private class ControlledRepository : SessionRepository {
    override val session = MutableStateFlow<Session>(Session.SignedOut())
    var answer = CompletableDeferred<SessionResult>()
    var callCount = 0
    val acceptedLosses = mutableListOf<Boolean>()
    val signIns = mutableListOf<Pair<String, Boolean>>()

    override suspend fun signIn(idToken: String, losesUnfinished: Boolean) =
        call().also { signIns += idToken to losesUnfinished }

    override suspend fun signOut(losesUnfinished: Boolean) = call().also { acceptedLosses += losesUnfinished }

    override suspend fun createCrew(name: CrewName) = call()

    override suspend fun joinCrew(code: InviteCode) = call()

    override suspend fun renameCrew(name: CrewName) = call()

    override suspend fun removeCrewMember(memberId: String) = call()

    override suspend fun refreshCrew() = call()

    override suspend fun leaveCrew(losesUnfinished: Boolean) = call().also { acceptedLosses += losesUnfinished }

    override suspend fun deleteAccount(losesUnfinished: Boolean) = call().also { acceptedLosses += losesUnfinished }

    private suspend fun call(): SessionResult {
        callCount++
        return answer.await()
    }
}

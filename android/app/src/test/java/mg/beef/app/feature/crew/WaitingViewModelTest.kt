package mg.beef.app.feature.crew

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.crew.ui.WaitingSign
import mg.beef.app.feature.crew.ui.WaitingViewModel
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.domain.SessionResult
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val MINUTE = 60_000L

@OptIn(ExperimentalCoroutinesApi::class)
class WaitingViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val memory = FakeMemory()
    private val isOnline = MutableStateFlow(true)
    private var server = WaitingServer()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun waiting(test: suspend TestScope.(WaitingViewModel) -> Unit) = runTest(dispatcher) {
        val viewModel = WaitingViewModel(server, memory, isOnline)
        runCurrent()
        test(viewModel)
    }

    private fun WaitingViewModel.arrivedNames() = uiState.value.arrived.map { it.name }

    @Test
    fun `l'app regarde seule, tout de suite puis régulièrement`() = waiting { viewModel ->
        backgroundScope.launch { viewModel.watch() }
        runCurrent()
        assertEquals("Tout de suite", 1, server.checkCount)

        advanceTimeBy(MINUTE)
        assertEquals(12, server.checkCount)
    }

    @Test
    fun `un serveur lent ne reçoit qu'un appel à la fois`() {
        server = WaitingServer(answerMillis = MINUTE)
        waiting { viewModel ->
            backgroundScope.launch { viewModel.watch() }
            advanceTimeBy(5 * MINUTE)

            assertTrue(server.checkCount >= 4)
            assertEquals(1, server.mostAtOnce)
        }
    }

    @Test
    fun `une panne se dit, puis l'attente reprend seule`() = waiting { viewModel ->
        server.result = SessionResult.Failed(SessionError.SERVICE_UNAVAILABLE)
        backgroundScope.launch { viewModel.watch() }
        runCurrent()
        assertEquals(WaitingSign.SERVICE_DOWN, viewModel.uiState.value.sign)

        server.result = SessionResult.Done
        advanceTimeBy(MINUTE)
        assertEquals(WaitingSign.WAITING, viewModel.uiState.value.sign)
    }

    @Test
    fun `le réseau revenu, on n'attend pas la fin de la pause`() = waiting { viewModel ->
        isOnline.value = false
        server.result = SessionResult.Failed(SessionError.OFFLINE)
        backgroundScope.launch { viewModel.watch() }
        advanceTimeBy(5 * MINUTE)
        assertEquals(WaitingSign.OFFLINE, viewModel.uiState.value.sign)

        server.result = SessionResult.Done
        isOnline.value = true
        advanceTimeBy(2_000)
        assertEquals(WaitingSign.WAITING, viewModel.uiState.value.sign)
    }

    @Test
    fun `trop d'essais ralentit sans inquiéter`() = waiting { viewModel ->
        server.result = SessionResult.Failed(SessionError.TOO_MANY_ATTEMPTS)
        backgroundScope.launch { viewModel.watch() }
        advanceTimeBy(MINUTE)

        assertEquals(WaitingSign.WAITING, viewModel.uiState.value.sign)
        assertTrue(server.checkCount in 2..4)
    }

    @Test
    fun `une arrivée se montre une seule fois, même après une réouverture`() = waiting { viewModel ->
        server.session.value = Session.InCrew(crewWith("Chloé"))
        runCurrent()
        assertEquals(listOf("Chloé"), viewModel.arrivedNames())

        viewModel.onArrivalShown()
        // La bande est relue pendant le moment : il continue.
        server.session.value = Session.InCrew(crewWith("Chloé").copy(name = "Autre nom"))
        runCurrent()
        assertEquals(listOf("Chloé"), viewModel.arrivedNames())

        val reopened = WaitingViewModel(server, memory, isOnline)
        runCurrent()
        assertEquals(emptyList<String>(), reopened.arrivedNames())

        viewModel.endArrival()
        assertEquals(emptyList<String>(), viewModel.arrivedNames())
    }

    @Test
    fun `une arrivée apprise app fermée se montre à l'ouverture`() {
        memory.waitedCrewId = aloneCrew.id
        server.session.value = Session.InCrew(crewWith("Chloé", "Ben"))

        waiting { viewModel -> assertEquals(listOf("Chloé", "Ben"), viewModel.arrivedNames()) }
    }

    @Test
    fun `rejoindre une bande déjà prête ne montre aucune arrivée`() {
        server.session.value = Session.WithoutCrew
        waiting { viewModel ->
            server.session.value = Session.InCrew(crewWith("Chloé"))
            runCurrent()

            assertEquals(emptyList<String>(), viewModel.arrivedNames())
            assertFalse(viewModel.uiState.value.isInviting)
        }
    }

    @Test
    fun `on arrive sur l'invitation, et le choix d'explorer survit à une réouverture`() = waiting { viewModel ->
        assertTrue(viewModel.uiState.value.isInviting)

        viewModel.explore()
        runCurrent()
        val reopened = WaitingViewModel(server, memory, isOnline)
        runCurrent()
        assertFalse(viewModel.uiState.value.isInviting)
        assertFalse(reopened.uiState.value.isInviting)

        reopened.invite()
        runCurrent()
        assertTrue(reopened.uiState.value.isInviting)
    }

    @Test
    fun `une nouvelle bande recommence par l'invitation`() = waiting { viewModel ->
        viewModel.explore()
        server.session.value = Session.InCrew(aloneCrew.copy(id = "c2"))
        runCurrent()

        assertTrue(viewModel.uiState.value.isInviting)
    }
}

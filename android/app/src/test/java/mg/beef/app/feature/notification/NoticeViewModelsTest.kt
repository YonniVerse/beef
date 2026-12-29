package mg.beef.app.feature.notification

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.notification.domain.AlertAccess
import mg.beef.app.feature.notification.domain.AlertState
import mg.beef.app.feature.notification.domain.NotificationTarget
import mg.beef.app.feature.notification.domain.VisiblePage
import mg.beef.app.feature.notification.ui.AlertsViewModel
import mg.beef.app.feature.notification.ui.NotificationsViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoticeViewModelsTest {
    private val repository = MemoryNotifications()
    private val opened = MutableStateFlow<List<String>?>(listOf("n2", "n1"))
    private val pages = mutableListOf<NotificationTarget?>()

    @Before
    fun start() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun stop() = Dispatchers.resetMain()

    @Test
    fun `toucher une notification groupée ouvre sa page une fois et lit tout`() {
        repository.notifications.value = listOf(toRate, photos)
        val viewModel = NotificationsViewModel(repository, opened, MutableStateFlow<VisiblePage?>(null))

        viewModel.open(listOf("n2", "n1")) { pages += it }

        assertEquals(listOf<NotificationTarget?>(NotificationTarget.Meal("m1")), pages)
        assertTrue(repository.notifications.value.all { it.isRead })
        assertNull(viewModel.openedIds.value)
    }

    @Test
    fun `effacée entre-temps, elle mène à la liste`() {
        val viewModel = NotificationsViewModel(repository, opened, MutableStateFlow<VisiblePage?>(null))

        viewModel.open(listOf("disparue")) { pages += it }

        assertEquals(listOf(null), pages)
    }

    @Test
    fun `la question vient une fois, et l'accord rattrape le chrono`() {
        val access = FakeAccess()
        var caughtUp = 0
        val viewModel = AlertsViewModel(access) { caughtUp++ }
        assertFalse("Jamais à l'ouverture", viewModel.isOffering.value)

        viewModel.offerOnce()
        assertTrue(viewModel.isOffering.value)
        viewModel.endOffer()
        viewModel.offerOnce()
        assertFalse(viewModel.isOffering.value)

        access.state = AlertState.ALLOWED
        viewModel.refresh()
        viewModel.refresh()
        assertEquals(AlertState.ALLOWED, viewModel.state.value)
        assertEquals(1, caughtUp)
    }
}

private class FakeAccess : AlertAccess {
    override val isSilent = MutableStateFlow(false)

    override fun silence(isSilent: Boolean) {
        this.isSilent.value = isSilent
    }

    override var state = AlertState.NOT_ASKED
    private var isOffered = false

    override fun takeOffer(): Boolean = !isOffered.also { isOffered = true }

    override fun takePrompt(): Boolean = false

    override fun markPrompted() = Unit
}

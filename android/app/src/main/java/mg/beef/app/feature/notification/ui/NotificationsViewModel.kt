package mg.beef.app.feature.notification.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.feature.notification.domain.Notification
import mg.beef.app.feature.notification.domain.NotificationRepository
import mg.beef.app.feature.notification.domain.NotificationTarget
import mg.beef.app.feature.notification.domain.VisiblePage

/** [opened] reçoit ce qui est touché sur le téléphone, [visiblePage] garde la page que la personne regarde. */
class NotificationsViewModel(
    private val repository: NotificationRepository,
    private val opened: MutableStateFlow<List<String>?>,
    private val visiblePage: MutableStateFlow<VisiblePage?>
) : ViewModel() {
    /** Nul le temps de lire le téléphone. */
    val notifications: StateFlow<List<Notification>?> =
        repository.notifications.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val openedIds: StateFlow<List<String>?> = opened.asStateFlow()

    init {
        viewModelScope.launch { repository.forgetOld() }
    }

    fun markRead(notification: Notification) {
        viewModelScope.launch { repository.markRead(notification.id) }
    }

    fun markAllRead() {
        viewModelScope.launch { repository.markAllRead() }
    }

    /** [onOpen] reçoit ce que montre la plus récente, ou `null` s'il n'y a plus rien à ouvrir. */
    fun open(ids: List<String>, onOpen: (NotificationTarget?) -> Unit) {
        opened.value = null
        viewModelScope.launch {
            val touched = notifications.filterNotNull().first().filter { it.id in ids }
            touched.forEach { repository.markRead(it.id) }
            onOpen(touched.firstOrNull()?.target)
        }
    }

    fun onPageShown(page: VisiblePage?) {
        visiblePage.value = page
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                val push = services.push
                NotificationsViewModel(services.notificationRepository, push.openedIds, push.visiblePage)
            }
        }
    }
}

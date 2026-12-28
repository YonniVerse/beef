package mg.beef.app.feature.notification.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.feature.notification.domain.Notification
import mg.beef.app.feature.notification.domain.NotificationRepository

class NotificationsViewModel(private val repository: NotificationRepository) : ViewModel() {
    /** Nul le temps de lire le téléphone. */
    val notifications: StateFlow<List<Notification>?> =
        repository.notifications.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch { repository.forgetOld() }
    }

    fun markRead(notification: Notification) {
        viewModelScope.launch { repository.markRead(notification.id) }
    }

    fun markAllRead() {
        viewModelScope.launch { repository.markAllRead() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                NotificationsViewModel((this[APPLICATION_KEY] as BeefApplication).services.notificationRepository)
            }
        }
    }
}

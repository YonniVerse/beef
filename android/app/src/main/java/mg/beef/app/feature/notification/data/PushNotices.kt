package mg.beef.app.feature.notification.data

import android.app.NotificationManager
import android.content.Context
import androidx.core.content.getSystemService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mg.beef.app.feature.notification.domain.Notification
import mg.beef.app.feature.notification.domain.NotificationRepository
import mg.beef.app.feature.notification.domain.VisiblePage
import mg.beef.app.feature.notification.domain.topic
import mg.beef.app.feature.profile.domain.NotificationTopic
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.Session

/** Le numéro 1 est celui des commandes. */
private const val NOTICE_ID = 2

/** Notifications du serveur, affichées par le téléphone. */
class PushNotices(
    private val context: Context,
    private val repository: NotificationRepository,
    private val mutedTopics: Flow<Set<NotificationTopic>?>,
    private val session: Flow<Session>,
    private val visiblePage: StateFlow<VisiblePage?>,
    private val isSilent: StateFlow<Boolean>
) {
    private val manager = checkNotNull(context.getSystemService<NotificationManager>())
    private val oneAtATime = Mutex()

    /** Retire ce qui a été lu dans l'app, et tout à la déconnexion. */
    suspend fun follow() = combine(session, repository.notifications) { current, all ->
        if (current is Session.InCrew) all.filter { !it.isRead }.map { it.id }.toSet() else emptySet()
    }.collect { unreadIds -> oneAtATime.withLock { removeOthers(unreadIds) } }

    private fun removeOthers(unreadIds: Set<String>) = displayed()
        .filter { shown -> shown.notification.noticeIds.none { it in unreadIds } }
        .forEach { manager.cancel(it.tag, NOTICE_ID) }

    private fun displayed() = manager.activeNotifications.filter { it.id == NOTICE_ID }

    /** Faux si le téléphone ne l'a pas encore reçue du serveur. */
    suspend fun show(id: String): Boolean = oneAtATime.withLock {
        val crew = (session.first() as? Session.InCrew)?.crew ?: return true
        val all = repository.notifications.first()
        val notification = all.find { it.id == id } ?: return false
        if (isWanted(notification)) post(notification, all, crew)
        true
    }

    /** Un type coupé hors ligne n'est pas encore connu du serveur. */
    private suspend fun isWanted(notification: Notification): Boolean = manager.areNotificationsEnabled() &&
        !notification.isRead &&
        visiblePage.value?.shows(notification) != true &&
        notification.type.topic !in mutedTopics.first().orEmpty()

    private fun post(notification: Notification, all: List<Notification>, crew: Crew) {
        val tag = notification.tag
        val shownIds = displayed().find { it.tag == tag }?.notification?.noticeIds.orEmpty()
        val together = all.filter { it.id == notification.id || (it.id in shownIds && !it.isRead) }
        val notice = context.pushNotice(together, crew, isUpdate = notification.id in shownIds, isSilent.value)
        manager.notify(tag, NOTICE_ID, notice)
    }
}

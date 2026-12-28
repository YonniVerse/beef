package mg.beef.app.feature.notification.data

import androidx.room.withTransaction
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.LastReadPayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.NotificationRow
import mg.beef.app.core.data.database.queue
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.notification.domain.Notification
import mg.beef.app.feature.notification.domain.NotificationRepository
import mg.beef.app.feature.notification.domain.NotificationSubject
import mg.beef.app.feature.notification.domain.NotificationTarget
import mg.beef.app.feature.notification.domain.NotificationType

private const val KEPT_DAYS = 90L

class RoomNotificationRepository(
    private val database: BeefDatabase,
    private val scheduler: SyncScheduler,
    private val now: () -> Long
) : NotificationRepository {
    private val oldest: Long get() = now() - TimeUnit.DAYS.toMillis(KEPT_DAYS)

    override val notifications: Flow<List<Notification>> = flow { emitAll(database.notifications.observe(oldest)) }
        .map { rows -> rows.mapNotNull { it.toNotification() } }.distinctUntilChanged()

    override suspend fun markRead(id: String) {
        val isNew = database.withTransaction {
            val isUnread = notifications.first().any { it.id == id && !it.isRead }
            if (isUnread) database.queue(EntryKind.READ_NOTIFICATION, id, body = "")
            isUnread
        }
        if (isNew) scheduler.request()
    }

    override suspend fun markAllRead() {
        val hasUnread = database.withTransaction {
            val received = database.notifications.observe(oldest).first()
            val lastId = received.maxOfOrNull { it.notification.id }
            val isAnyUnread = received.any { !it.isSeen }
            if (lastId != null && isAnyUnread) {
                database.pending.removeReadsUpTo(lastId)
                val body = BeefJson.encodeToString(LastReadPayload(lastId))
                database.queue(EntryKind.READ_NOTIFICATIONS, lastId, body)
            }
            isAnyUnread
        }
        if (hasUnread) scheduler.request()
    }

    override suspend fun forgetOld() = database.withTransaction {
        database.notifications.deleteBefore(oldest)
        database.plans().forgetCancelledOutings()
    }
}

/** Rend `null` pour un type que cette version ne sait pas dire. */
private fun NotificationRow.toNotification(): Notification? {
    val type = NotificationType.entries.find { it.code == notification.type } ?: return null
    val target = when (type.subject) {
        NotificationSubject.MEAL -> mealId?.let(NotificationTarget::Meal)
        NotificationSubject.OUTING -> outingId?.let(NotificationTarget::Outing) ?: mealId?.let(NotificationTarget::Meal)
        NotificationSubject.CREW -> NotificationTarget.Crew
    }
    return with(notification) {
        Notification(id, type, subjectId, actorId, occurredAt, isSeen, subjectAt, placeName, target)
    }
}

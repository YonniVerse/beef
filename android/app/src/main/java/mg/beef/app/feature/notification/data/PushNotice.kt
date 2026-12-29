package mg.beef.app.feature.notification.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import mg.beef.app.MainActivity
import mg.beef.app.R
import mg.beef.app.feature.notification.domain.Notification
import mg.beef.app.feature.notification.domain.topic
import mg.beef.app.feature.notification.ui.actorIn
import mg.beef.app.feature.notification.ui.detail
import mg.beef.app.feature.notification.ui.title
import mg.beef.app.feature.profile.domain.NotificationTopic
import mg.beef.app.feature.profile.ui.label
import mg.beef.app.feature.session.domain.Crew

private const val OPEN_NOTICES = "mg.beef.app.OPEN_NOTICES"
private const val NOTICE_IDS = "noticeIds"

/** Tout ce qui parle du même repas ou de la même sortie se partage une notification du téléphone. */
val Notification.tag: String get() = "${type.subject}:$subjectId"

val android.app.Notification.noticeIds: List<String>
    get() = extras.getStringArray(NOTICE_IDS).orEmpty().toList()

/**
 * [notices] parlent du même sujet, la plus récente d'abord. Le nom d'une personne et celui d'un lieu ne se lisent que
 * sur un téléphone déverrouillé, si la personne cache les contenus privés.
 */
fun Context.pushNotice(
    notices: List<Notification>,
    crew: Crew,
    isUpdate: Boolean,
    isSilent: Boolean
): android.app.Notification {
    val latest = notices.first()
    val titles = notices.map { it.title(resources, it.actorIn(crew)) }
    val ids = notices.map { it.id }.toTypedArray()
    val builder = noticeBuilder(latest.type.topic)
        .setContentTitle(titles.first())
        .setContentText(latest.detail(resources))
        .setWhen(latest.occurredAt)
        .setShowWhen(true)
        .setAutoCancel(true)
        .setOnlyAlertOnce(isUpdate)
        .setSilent(isSilent)
        .setCategory(NotificationCompat.CATEGORY_SOCIAL)
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setPublicVersion(noticeBuilder(latest.type.topic).setContentTitle(getString(R.string.push_public)).build())
        .setContentIntent(opening(latest.tag, ids))
        .addExtras(Bundle().apply { putStringArray(NOTICE_IDS, ids) })
    if (notices.size > 1) {
        val lines = NotificationCompat.InboxStyle()
        titles.forEach(lines::addLine)
        builder.setStyle(lines).setSubText(resources.getQuantityString(R.plurals.push_count, ids.size, ids.size))
    }
    return builder.build()
}

private fun Context.noticeBuilder(topic: NotificationTopic) =
    NotificationCompat.Builder(this, topic.code).setSmallIcon(R.drawable.ic_mark)

/** Un canal par type du profil : chacun se règle aussi dans les réglages du téléphone. */
fun Context.createNoticeChannels() {
    val channels = NotificationTopic.entries.map {
        NotificationChannel(it.code, getString(it.label), NotificationManager.IMPORTANCE_DEFAULT)
    }
    getSystemService<NotificationManager>()?.createNotificationChannels(channels)
}

private fun Context.opening(tag: String, ids: Array<String>): PendingIntent {
    val intent = Intent(this, MainActivity::class.java).setAction(OPEN_NOTICES).putExtra(NOTICE_IDS, ids)
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    return PendingIntent.getActivity(this, tag.hashCode(), intent, flags)
}

/** Rend `null` si l'app n'a pas été ouverte depuis une de ces notifications. */
fun Intent.readNoticeIds(): List<String>? =
    takeIf { it.action == OPEN_NOTICES }?.getStringArrayExtra(NOTICE_IDS)?.toList()

package mg.beef.app.feature.order.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import mg.beef.app.MainActivity
import mg.beef.app.R
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.domain.OrderLink

private const val CHANNEL = "orders"
private const val OPEN_ORDER = "mg.beef.app.OPEN_ORDER"
private const val ORDER_SERVED = "mg.beef.app.ORDER_SERVED"
private const val ORDER_ID = "orderId"

/** Elle ne nomme pas le lieu : elle se lit sur un écran verrouillé. */
fun Context.orderNotice(order: Order, isForgotten: Boolean): Notification {
    createChannel()
    val title = if (isForgotten) R.string.order_notice_forgotten else R.string.order_notice_running
    val text = if (isForgotten) R.string.order_notice_forgotten_reason else R.string.order_notice_running_reason
    val action = if (isForgotten) R.string.order_tell_wait else R.string.order_served
    return NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_mark)
        .setContentTitle(getString(title))
        .setContentText(getString(text))
        .setWhen(order.startedAt)
        .setShowWhen(true)
        .setUsesChronometer(!isForgotten)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
        .setContentIntent(opening(OrderLink(order.id, isServed = false)))
        // Passé trois heures, « C'est servi » inventerait la durée : la page la demande.
        .addAction(0, getString(action), opening(OrderLink(order.id, isServed = !isForgotten)))
        .build()
}

private fun Context.createChannel() {
    val channel =
        NotificationChannel(CHANNEL, getString(R.string.order_channel), NotificationManager.IMPORTANCE_LOW)
    getSystemService<NotificationManager>()?.createNotificationChannel(channel)
}

private fun Context.opening(link: OrderLink): PendingIntent {
    val intent = Intent(this, MainActivity::class.java)
        .setAction(if (link.isServed) ORDER_SERVED else OPEN_ORDER)
        .putExtra(ORDER_ID, link.orderId)
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    return PendingIntent.getActivity(this, link.orderId.hashCode(), intent, flags)
}

/** Rend `null` si l'app n'a pas été ouverte depuis une commande. */
fun Intent.readOrderLink(): OrderLink? {
    if (action != OPEN_ORDER && action != ORDER_SERVED) return null
    return getStringExtra(ORDER_ID)?.let { OrderLink(it, isServed = action == ORDER_SERVED) }
}

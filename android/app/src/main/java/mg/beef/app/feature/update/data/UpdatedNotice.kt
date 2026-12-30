package mg.beef.app.feature.update.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import mg.beef.app.BuildConfig
import mg.beef.app.MainActivity
import mg.beef.app.R

private const val CHANNEL = "updates"

/** 1 est aux commandes, 2 aux nouvelles du groupe : chacun efface au démarrage ce qui porte son numéro. */
private const val NOTICE_ID = 3

/** Android ferme l'app qu'il remplace et lui interdit de se rouvrir seule : cette notification la rouvre d'un appui. */
class UpdatedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val manager = context.getSystemService<NotificationManager>() ?: return
        if (manager.areNotificationsEnabled()) manager.notify(NOTICE_ID, context.updatedNotice(manager))
    }
}

/** L'app est rouverte, la notification n'a plus rien à proposer. */
fun Context.clearUpdatedNotice() {
    getSystemService<NotificationManager>()?.cancel(NOTICE_ID)
}

private fun Context.updatedNotice(manager: NotificationManager): Notification {
    // Au-dessus de l'écran d'accueil, là où la personne se retrouve quand l'app se ferme.
    val channel = NotificationChannel(CHANNEL, getString(R.string.update_channel), NotificationManager.IMPORTANCE_HIGH)
    manager.createNotificationChannel(channel)
    val opening = PendingIntent.getActivity(
        this,
        NOTICE_ID,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    return NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_mark)
        .setContentTitle(getString(R.string.update_done_title, BuildConfig.VERSION_NAME))
        .setContentText(getString(R.string.update_done_reason))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(opening)
        .build()
}

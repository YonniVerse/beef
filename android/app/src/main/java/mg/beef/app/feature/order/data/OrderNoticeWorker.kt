package mg.beef.app.feature.order.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import mg.beef.app.BeefApplication

private const val REMINDER = "order-reminder"
private const val RESTORE = "order-restore"

/** Remet les notifications en accord avec les commandes, app fermée et sans réseau. */
class OrderNoticeWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        (applicationContext as BeefApplication).services.orderNotices.refresh()
        return Result.success()
    }

    companion object {
        fun schedule(context: Context, delayMillis: Long) = enqueue(context, REMINDER, delayMillis)

        fun restore(context: Context) = enqueue(context, RESTORE, delayMillis = 0)

        private fun enqueue(context: Context, name: String, delayMillis: Long) {
            val work = OneTimeWorkRequestBuilder<OrderNoticeWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, work)
        }
    }
}

/** Un redémarrage ou une mise à jour efface les notifications. L'heure de départ, elle, est dans la base. */
class OrderNoticeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val isRestoring = intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (isRestoring) OrderNoticeWorker.restore(context)
    }
}

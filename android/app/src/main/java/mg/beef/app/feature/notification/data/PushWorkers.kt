package mg.beef.app.feature.notification.data

import android.content.Context
import android.os.Build
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit
import mg.beef.app.BeefApplication
import mg.beef.app.feature.notification.domain.DeviceScheduler

private const val DEVICE_WORK = "push-device"
private const val NOTICE_ID = "noticeId"
private const val BACKOFF_SECONDS = 30L

private fun OneTimeWorkRequest.Builder.whenOnline() =
    setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)

/** Synchronise puis affiche, même app fermée. */
class NoticeWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val id = inputData.getString(NOTICE_ID) ?: return Result.failure()
        val isDone = (applicationContext as BeefApplication).services.push.reception.receive(id)
        return if (isDone) Result.success() else Result.retry()
    }

    companion object {
        /** Urgent, sinon un téléphone en veille attendrait des heures. Avant Android 12, cela exigerait un service. */
        fun schedule(context: Context, id: String) {
            val work = OneTimeWorkRequestBuilder<NoticeWorker>().whenOnline().setInputData(workDataOf(NOTICE_ID to id))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                work.setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            }
            WorkManager.getInstance(context).enqueueUniqueWork("notice-$id", ExistingWorkPolicy.KEEP, work.build())
        }
    }
}

/** Donne au serveur l'identifiant de ce téléphone. */
class DeviceWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val isDone = (applicationContext as BeefApplication).services.push.device.register()
        return if (isDone) Result.success() else Result.retry()
    }
}

class WorkDeviceScheduler(private val context: Context) : DeviceScheduler {
    override fun request() {
        val work = OneTimeWorkRequestBuilder<DeviceWorker>().whenOnline().build()
        WorkManager.getInstance(context).enqueueUniqueWork(DEVICE_WORK, ExistingWorkPolicy.REPLACE, work)
    }

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(DEVICE_WORK)
    }
}

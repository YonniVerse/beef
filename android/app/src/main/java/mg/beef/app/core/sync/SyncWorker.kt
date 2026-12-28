package mg.beef.app.core.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import mg.beef.app.BeefApplication

private const val WORK_NAME = "sync"
private const val BACKOFF_SECONDS = 30L

interface SyncScheduler {
    fun request()

    fun cancel()
}

/** WorkManager garde la demande si l'app se ferme, et attend le réseau. */
class WorkSyncScheduler(private val context: Context) : SyncScheduler {
    /**
     * Remplace le passage prévu ou en cours : une saisie ajoutée pendant qu'il finit ne peut pas être oubliée, et
     * l'interrompre ne perd rien puisque tout se rejoue. Une pause demandée par le serveur reste respectée.
     */
    override fun request() {
        val work = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.LINEAR, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, work)
    }

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}

class SyncWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val services = (applicationContext as BeefApplication).services
        val outcome = services.synchronizer.run()
        // Quelqu'un a pu arrêter une commande : la notification s'éteint avant que ce processus se ferme.
        services.orderNotices.refresh()
        return when (outcome) {
            SyncOutcome.RETRY_LATER -> Result.retry()

            SyncOutcome.DONE -> {
                services.deleteOrphanPhotos()
                Result.success()
            }

            // Sans session, réessayer ne sert à rien : la connexion relance un passage.
            SyncOutcome.SIGNED_OUT -> Result.success()
        }
    }
}

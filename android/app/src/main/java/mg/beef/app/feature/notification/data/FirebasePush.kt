package mg.beef.app.feature.notification.data

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import mg.beef.app.BeefApplication
import mg.beef.app.BuildConfig
import mg.beef.app.feature.notification.domain.PushSource

private const val NOTIFICATION_ID = "notificationId"
private val LongestGoodbye = 10.seconds

/** À appeler au démarrage : Android peut réveiller l'app pour un message sans ouvrir d'écran. */
fun startFirebase(context: Context) {
    if (!FirebasePush.isAvailable || FirebaseApp.getApps(context).isNotEmpty()) return
    val options = FirebaseOptions.Builder()
        .setApplicationId(BuildConfig.FIREBASE_APP_ID)
        .setApiKey(BuildConfig.FIREBASE_API_KEY)
        .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
        .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
        .build()
    FirebaseApp.initializeApp(context, options)
}

object FirebasePush : PushSource {
    override val isAvailable: Boolean = BuildConfig.FIREBASE_APP_ID.isNotEmpty()

    override suspend fun register(): Boolean = FirebaseMessaging.getInstance().register().succeeds()

    /** Sans réseau, tant pis : un message qui arriverait quand même ne trouverait plus de session. */
    override suspend fun unregister() {
        withTimeoutOrNull(LongestGoodbye) { FirebaseMessaging.getInstance().unregister().succeeds() }
    }
}

private suspend fun Task<Void>.succeeds(): Boolean = suspendCancellableCoroutine { waiting ->
    addOnCompleteListener(Runnable::run) { waiting.resume(it.isSuccessful) }
}

class BeefMessagingService : FirebaseMessagingService() {
    private val services get() = (application as BeefApplication).services

    /** Aussi quand Firebase change l'identifiant de lui-même. */
    override fun onRegistered(installationId: String) = services.push.device.onRegistered(installationId)

    /** Ancien signal, remplacé par [onRegistered] : s'il venait encore, l'envoi se rejoue sans risque. */
    @Deprecated("Firebase appelle onRegistered.")
    override fun onNewToken(token: String) = WorkDeviceScheduler(this).request()

    override fun onMessageReceived(message: RemoteMessage) {
        message.data[NOTIFICATION_ID]?.let { NoticeWorker.schedule(this, it) }
    }

    /** Trop de messages pendant une longue absence : la liste de l'app, elle, sera complète. */
    override fun onDeletedMessages() = services.syncScheduler.request()
}

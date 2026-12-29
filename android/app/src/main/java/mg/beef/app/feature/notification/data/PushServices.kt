package mg.beef.app.feature.notification.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import mg.beef.app.core.data.api.ProfileApi
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.notification.domain.NotificationRepository
import mg.beef.app.feature.notification.domain.VisiblePage
import mg.beef.app.feature.profile.domain.ProfileRepository
import mg.beef.app.feature.session.domain.SessionRepository

/** Ce que les notifications du téléphone lisent dans l'app. */
class PushSources(
    val api: ProfileApi,
    val notifications: NotificationRepository,
    val profile: ProfileRepository,
    val session: SessionRepository,
    val synchronize: suspend () -> SyncOutcome
)

/** Notifications affichées par le téléphone, app fermée comprise. */
class PushServices(private val context: Context, sources: PushSources) {
    private val source = FirebasePush
    val alerts = PhoneAlerts(context, source.isAvailable)

    /** Page affichée en ce moment, vide quand l'app est en arrière-plan. */
    val visiblePage = MutableStateFlow<VisiblePage?>(null)

    /** Notifications touchées sur le téléphone, jusqu'à ce que l'app les ouvre. */
    val openedIds = MutableStateFlow<List<String>?>(null)
    val device = PushDevice(
        source = source,
        session = sources.session.session,
        memory = DeviceMemory(context, System::currentTimeMillis),
        scheduler = WorkDeviceScheduler(context),
        send = sources.api::registerDevice
    )
    private val notices = PushNotices(
        context = context,
        repository = sources.notifications,
        mutedTopics = sources.profile.mutedTopics,
        session = sources.session.session,
        visiblePage = visiblePage,
        isSilent = alerts.isSilent
    )
    val reception = PushReception(sources.synchronize, notices::show)

    /** Sans la configuration de Firebase, rien n'arrivera : il n'y a rien à suivre. */
    fun followIn(scope: CoroutineScope) {
        if (!source.isAvailable) return
        // Avant toute réception : sans son canal, Android jette une notification.
        context.createNoticeChannels()
        scope.launch { device.follow() }
        scope.launch { notices.follow() }
    }
}

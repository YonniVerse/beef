package mg.beef.app.feature.notification.domain

/** Service qui réveille le téléphone. */
interface PushSource {
    /** Faux si l'app a été construite sans sa configuration. */
    val isAvailable: Boolean

    /** Demande l'identifiant de ce téléphone, qui arrive ensuite à part. Faux s'il faut réessayer. */
    suspend fun register(): Boolean

    suspend fun unregister()
}

/** Relance l'enregistrement du téléphone quand le réseau est là. */
interface DeviceScheduler {
    fun request()

    fun cancel()
}

/** Page que la personne a sous les yeux. [isList] : la liste des notifications. */
data class VisiblePage(val target: NotificationTarget?, val isList: Boolean = false) {
    fun shows(notification: Notification): Boolean =
        isList || (notification.target != null && notification.target == target)
}

package mg.beef.app.feature.notification.data

import android.content.Context
import androidx.core.content.edit
import java.util.concurrent.TimeUnit

private const val INSTALLATION = "installationId"
private const val SENT_CREW = "sentCrewId"
private const val SENT_AT = "sentAt"
private val Freshness = TimeUnit.DAYS.toMillis(1)

/** Dernier identifiant donné par Firebase, et la bande pour laquelle le serveur l'a reçu. */
class DeviceMemory(context: Context, private val now: () -> Long) {
    private val preferences = context.getSharedPreferences("push", Context.MODE_PRIVATE)
    val installationId: String? get() = preferences.getString(INSTALLATION, null)

    /** Une fois par jour, on recommence : le serveur a pu oublier ce téléphone sans pouvoir le dire. */
    fun isSentFor(crewId: String): Boolean = preferences.getString(SENT_CREW, null) == crewId &&
        now() - preferences.getLong(SENT_AT, 0) in 0..Freshness

    /** Vrai si le serveur ne l'a pas encore. */
    fun keep(id: String): Boolean {
        if (id == installationId && preferences.contains(SENT_CREW)) return false
        preferences.edit { clear().putString(INSTALLATION, id) }
        return true
    }

    /** L'identifiant a pu changer, ou la session se fermer, pendant l'envoi. */
    fun markSent(id: String, crewId: String) {
        if (id == installationId) preferences.edit { putString(SENT_CREW, crewId).putLong(SENT_AT, now()) }
    }

    fun forget() = preferences.edit { clear() }
}

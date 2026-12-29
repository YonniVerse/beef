package mg.beef.app.feature.notification.data

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.content.edit
import androidx.core.content.getSystemService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mg.beef.app.feature.notification.domain.AlertAccess
import mg.beef.app.feature.notification.domain.AlertState

private const val PROMPTED = "isPermissionAsked"
private const val OFFERED = "isAlertOffered"
private const val SILENT = "isSilent"

/** [hasPush] : l'app peut être réveillée par Firebase. */
class PhoneAlerts(private val context: Context, private val hasPush: Boolean) : AlertAccess {
    // Le nom vient du chrono, premier à poser la question : une réponse déjà donnée reste connue.
    private val settings by lazy { context.getSharedPreferences("orders", Context.MODE_PRIVATE) }
    private val isAllowed: Boolean
        get() = checkNotNull(context.getSystemService<NotificationManager>()).areNotificationsEnabled()

    /** Avant Android 13, il n'y a pas de question : tout est permis, sauf blocage dans les réglages. */
    private val canPrompt: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !isAllowed &&
            !settings.getBoolean(PROMPTED, false)

    override val state: AlertState
        get() = when {
            !hasPush -> AlertState.IN_APP_ONLY
            isAllowed -> AlertState.ALLOWED
            canPrompt -> AlertState.NOT_ASKED
            else -> AlertState.REFUSED
        }

    private val mutableIsSilent by lazy { MutableStateFlow(settings.getBoolean(SILENT, false)) }
    override val isSilent: StateFlow<Boolean> get() = mutableIsSilent

    override fun silence(isSilent: Boolean) {
        settings.edit { putBoolean(SILENT, isSilent) }
        mutableIsSilent.value = isSilent
    }

    override fun takeOffer(): Boolean = hasPush && take(OFFERED)

    override fun takePrompt(): Boolean = take(PROMPTED)

    private fun take(question: String): Boolean {
        if (!canPrompt || settings.getBoolean(OFFERED, false)) return false
        settings.edit { putBoolean(question, true) }
        return true
    }

    override fun markPrompted() = settings.edit { putBoolean(PROMPTED, true) }
}

package mg.beef.app

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import mg.beef.app.core.data.api.PersonPayload
import mg.beef.app.core.data.api.SessionPayload

/**
 * Ouvre Beef avec un affichage donné et, au besoin, une session créée sur le serveur du poste :
 * `adb shell am start --activity-clear-task -n mg.beef.app/.DebugStartActivity --es token <jeton>
 * --es userId <compte> --ez dark true --ef fontScale 2 --ez landscape true`.
 */
class DebugStartActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DebugDisplay.isDark = if (intent.hasExtra("dark")) intent.getBooleanExtra("dark", false) else null
        DebugDisplay.fontScale = if (intent.hasExtra("fontScale")) intent.getFloatExtra("fontScale", 1f) else null
        openGivenSession()
        LandscapeForcer.isActive = intent.getBooleanExtra("landscape", false)
        application.unregisterActivityLifecycleCallbacks(LandscapeForcer)
        application.registerActivityLifecycleCallbacks(LandscapeForcer)
        val open = Intent(this, MainActivity::class.java)
        startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }

    /** La connexion Google demande une personne : un jeton donné par adb la remplace pendant un essai. */
    private fun openGivenSession() {
        val token = intent.getStringExtra("token") ?: return
        val userId = intent.getStringExtra("userId") ?: return
        val repository = (application as BeefApplication).services.sessionRepository
        // Cet écran se ferme aussitôt : la demande doit lui survivre.
        MainScope().launch { repository.openSession(SessionPayload(token, PersonPayload(userId, name = ""))) }
    }
}

/** Tourne Beef en paysage sans changer le réglage de rotation du téléphone. */
private object LandscapeForcer : Application.ActivityLifecycleCallbacks {
    var isActive = false

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (isActive && activity is MainActivity) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}

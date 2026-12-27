package mg.beef.app

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle

/**
 * Ouvre Beef sur un écran donné, pour les captures et les mesures :
 * `adb shell am start --activity-clear-task -n mg.beef.app/.DebugStartActivity --es stage WAITING
 * --es network OFFLINE --ez dark true --ef fontScale 2 --ez landscape true`.
 */
class DebugStartActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppServices.isDark = if (intent.hasExtra("dark")) intent.getBooleanExtra("dark", false) else null
        AppServices.fontScale = if (intent.hasExtra("fontScale")) intent.getFloatExtra("fontScale", 1f) else null
        AppServices.fakeSession.start(
            stage = intent.getStringExtra("stage")?.let(FakeStage::valueOf) ?: FakeStage.SIGNED_OUT,
            network = intent.getStringExtra("network")?.let(FakeNetwork::valueOf) ?: FakeNetwork.NORMAL
        )
        LandscapeForcer.isActive = intent.getBooleanExtra("landscape", false)
        application.unregisterActivityLifecycleCallbacks(LandscapeForcer)
        application.registerActivityLifecycleCallbacks(LandscapeForcer)
        val open = Intent(this, MainActivity::class.java)
        startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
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

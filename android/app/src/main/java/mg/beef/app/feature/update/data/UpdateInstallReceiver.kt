package mg.beef.app.feature.update.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import mg.beef.app.BeefApplication

class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val application = context.applicationContext as BeefApplication
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        application.services.updateInstaller.onInstallResult(status, pendingIntent(intent))
    }

    @Suppress("DEPRECATION")
    private fun pendingIntent(intent: Intent): Intent? = intent.getParcelableExtra(Intent.EXTRA_INTENT)
}

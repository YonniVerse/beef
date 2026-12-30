package mg.beef.app.feature.update

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import androidx.core.content.getSystemService
import mg.beef.app.BuildConfig
import mg.beef.app.MainActivity
import mg.beef.app.feature.update.data.UpdatedReceiver
import mg.beef.app.feature.update.data.clearUpdatedNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class UpdatedNoticeTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val manager = checkNotNull(context.getSystemService<NotificationManager>())

    private fun shown(): List<Notification> = shadowOf(manager).allNotifications

    @Test
    fun `une fois remplacee l app propose de la rouvrir`() {
        val replaced = Intent(Intent.ACTION_MY_PACKAGE_REPLACED).setPackage(context.packageName)
        val receivers = context.packageManager.queryBroadcastReceivers(replaced, 0).map { it.activityInfo.name }
        assertTrue(UpdatedReceiver::class.java.name in receivers)

        UpdatedReceiver().onReceive(context, replaced)

        val notice = shown().single()
        assertEquals("Beef ${BuildConfig.VERSION_NAME} est installé", notice.extras.getString(Notification.EXTRA_TITLE))
        notice.contentIntent.send()
        assertEquals(MainActivity::class.java.name, shadowOf(context).nextStartedActivity.component?.className)
    }

    @Test
    fun `la notification part quand l app s ouvre`() {
        UpdatedReceiver().onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        context.clearUpdatedNotice()

        assertTrue(shown().isEmpty())
    }

    @Test
    fun `sans notifications autorisees rien ne s affiche`() {
        shadowOf(manager).setNotificationsEnabled(false)
        UpdatedReceiver().onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))

        assertTrue(shown().isEmpty())
    }
}

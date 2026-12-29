package mg.beef.app.feature.notification

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Application
import android.app.NotificationManager
import androidx.core.content.getSystemService
import mg.beef.app.feature.notification.data.PhoneAlerts
import mg.beef.app.feature.notification.domain.AlertState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class PhoneAlertsTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val alerts = PhoneAlerts(context, hasPush = true)

    @Before
    fun refuse() = allow(isAllowed = false)

    /** Android refuse tant que la personne n'a pas répondu. */
    private fun allow(isAllowed: Boolean) {
        shadowOf(context.getSystemService<NotificationManager>()).setNotificationsEnabled(isAllowed)
        val shadow = shadowOf(context)
        if (isAllowed) shadow.grantPermissions(POST_NOTIFICATIONS) else shadow.denyPermissions(POST_NOTIFICATIONS)
    }

    @Test
    fun `la question se propose une seule fois, chrono compris`() {
        assertEquals(AlertState.NOT_ASKED, alerts.state)
        assertTrue(alerts.takeOffer())

        assertFalse(alerts.takeOffer())
        assertFalse("Déjà refusée après un repas", alerts.takePrompt())
        assertEquals("Le profil peut encore la poser", AlertState.NOT_ASKED, alerts.state)
    }

    @Test
    fun `refusée au premier chrono, elle ne revient pas après un repas`() {
        assertTrue(alerts.takePrompt())

        assertFalse(alerts.takePrompt())
        assertFalse(alerts.takeOffer())
        assertEquals(AlertState.REFUSED, alerts.state)
    }

    @Test
    fun `déjà autorisées, il n'y a rien à demander`() {
        allow(isAllowed = true)

        assertEquals(AlertState.ALLOWED, alerts.state)
        assertFalse(alerts.takeOffer())
        assertFalse(alerts.takePrompt())
    }

    @Test
    fun `elles sonnent au départ, et le choix du silence reste`() {
        assertFalse(alerts.isSilent.value)

        alerts.silence(true)

        assertTrue(alerts.isSilent.value)
        assertTrue(PhoneAlerts(context, hasPush = true).isSilent.value)
    }

    @Test
    fun `sans Firebase, seul le chrono a besoin de l'autorisation`() {
        val withoutPush = PhoneAlerts(context, hasPush = false)

        assertEquals(AlertState.IN_APP_ONLY, withoutPush.state)
        assertFalse(withoutPush.takeOffer())
        assertTrue(withoutPush.takePrompt())
    }

    @Test
    @Config(sdk = [30])
    fun `avant Android 13, un blocage vient des réglages du téléphone`() {
        assertEquals(AlertState.REFUSED, alerts.state)
        assertFalse(alerts.takeOffer())
        assertFalse(alerts.takePrompt())
    }
}

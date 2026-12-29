package mg.beef.app.feature.notification

import android.app.Application
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.notification.ui.NotificationBell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w360dp-h640dp-mdpi")
class NotificationBellTest {
    @get:Rule
    val screen = ScreenRule()

    @Test
    fun `la cloche affiche le bon compteur selon les états 0, 1, 3 et plus de 99`() {
        screen.show { NotificationBell(unreadCount = 0, onOpen = { }) }
        assertTrue(screen.isDescribed("Notifications, 0 non lues"))
        assertFalse("0" in screen.texts())
        assertTrue(screen.boundsOf("Notifications, 0 non lues").width >= 48f)
        assertTrue(screen.boundsOf("Notifications, 0 non lues").height >= 48f)

        screen.show { NotificationBell(unreadCount = 1, onOpen = { }) }
        assertTrue(screen.isDescribed("Notifications, 1 non lue"))
        assertTrue(screen.isShown("1"))

        screen.show { NotificationBell(unreadCount = 3, onOpen = { }) }
        assertTrue(screen.isDescribed("Notifications, 3 non lues"))
        assertTrue(screen.isShown("3"))

        screen.show { NotificationBell(unreadCount = 120, onOpen = { }) }
        assertTrue(screen.isDescribed("Notifications, 120 non lues"))
        assertTrue(screen.isShown("99+"))
    }

    @Test
    fun `en très grand texte, le compteur reste lisible sans réduire la cible tactile`() {
        RuntimeEnvironment.setFontScale(2f)
        var taps = 0
        screen.show { NotificationBell(unreadCount = 3, onOpen = { taps++ }) }

        val bounds = screen.boundsOf("Notifications, 3 non lues")
        assertTrue(bounds.height >= 48f)
        assertTrue(screen.isShown("3"))
        screen.tap("Notifications, 3 non lues")
        assertEquals(1, taps)
    }
}

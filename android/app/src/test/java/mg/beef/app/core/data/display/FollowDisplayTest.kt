package mg.beef.app.core.data.display

import android.app.Application
import android.graphics.drawable.ColorDrawable
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.theme.ColorTheme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Compte les demandes : le plan empêche de lancer ici la vraie activité. */
class CountingActivity : ComponentActivity() {
    var recreations = 0

    override fun recreate() {
        recreations++
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 36], application = Application::class)
class FollowDisplayTest {
    private val store = ThemeStore(RuntimeEnvironment.getApplication())
    private val activity = Robolectric.buildActivity(CountingActivity::class.java).setup().get()

    private fun recreationsAfter(change: () -> Unit): Int {
        activity.recreateOnDisplayChange(store)
        change()
        shadowOf(Looper.getMainLooper()).idle()
        return activity.recreations
    }

    @Test
    fun `les couleurs choisies s'appliquent tout de suite`() {
        assertEquals(1, recreationsAfter { store.chooseColors(ColorTheme.EMBER) })
    }

    @Test
    fun `rien ne bouge quand on garde les mêmes couleurs`() {
        assertEquals(0, recreationsAfter { store.chooseColors(ColorTheme.CLASSIC) })
    }

    @Test
    @Config(sdk = [28])
    fun `avant Android 12, Beef applique aussi la luminosité`() {
        assertEquals(1, recreationsAfter { store.choose(ThemeChoice.DARK) })
    }

    @Test
    @Config(sdk = [36])
    fun `depuis Android 12, le système applique la luminosité`() {
        assertEquals(0, recreationsAfter { store.choose(ThemeChoice.DARK) })
    }

    @Test
    fun `la fenêtre a le fond du thème avant le premier dessin`() {
        ColorTheme.entries.map { it.palette(isDark = true) }.forEach { palette ->
            activity.paintWindow(palette)

            assertEquals(palette.paper.toArgb(), (activity.window.decorView.background as ColorDrawable).color)
        }
    }
}

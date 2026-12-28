package mg.beef.app.core.data.display

import android.app.Application
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.core.content.edit
import mg.beef.app.BeefApplication
import mg.beef.app.MainActivity
import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.theme.ColorTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = BeefApplication::class, sdk = [28, 36])
class ThemeStoreTest {
    private val application: Application get() = RuntimeEnvironment.getApplication()

    /** Relu comme à une nouvelle ouverture de l'app. */
    private fun reopened() = ThemeStore(application)

    /** L'activité telle qu'elle s'ouvre, avant même son premier dessin. */
    private fun isDarkAtOpening(): Boolean {
        val configuration = Robolectric.buildActivity(MainActivity::class.java).get().resources.configuration
        return configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    private fun choose(theme: ThemeChoice) = (application as BeefApplication).themeStore.choose(theme)

    private fun setPhoneDark(isDark: Boolean) = RuntimeEnvironment.setQualifiers(if (isDark) "+night" else "+notnight")

    @Test
    fun `sans choix, Beef suit le téléphone`() {
        assertEquals(ThemeChoice.PHONE, reopened().theme.value)

        setPhoneDark(true)
        assertTrue(isDarkAtOpening())
        setPhoneDark(false)
        assertFalse(isDarkAtOpening())
    }

    @Test
    fun `le choix est gardé`() {
        ThemeChoice.entries.forEach { theme ->
            reopened().choose(theme)

            assertEquals(theme, reopened().theme.value)
        }
    }

    @Test
    @Config(sdk = [28])
    fun `clair ou sombre, le téléphone peut changer sans changer Beef`() {
        choose(ThemeChoice.DARK)
        setPhoneDark(false)
        assertTrue(isDarkAtOpening())

        choose(ThemeChoice.LIGHT)
        setPhoneDark(true)
        assertFalse(isDarkAtOpening())

        choose(ThemeChoice.PHONE)
        assertTrue(isDarkAtOpening())
    }

    /** Imposé aussi par l'activité, l'ancien choix resterait quand on revient à « Comme le téléphone ». */
    @Test
    @Config(sdk = [36])
    fun `depuis Android 12, seul le système impose le thème`() {
        choose(ThemeChoice.DARK)
        setPhoneDark(false)

        assertFalse(isDarkAtOpening())
    }

    @Test
    fun `imposer un thème garde la taille de texte du téléphone`() {
        RuntimeEnvironment.setFontScale(2f)
        choose(ThemeChoice.DARK)

        val activity = Robolectric.buildActivity(MainActivity::class.java).get()

        assertEquals(2f, activity.resources.configuration.fontScale)
    }

    @Test
    @Config(sdk = [36])
    fun `Android retient aussi le choix, pour l'écran d'ouverture`() {
        choose(ThemeChoice.DARK)

        val manager = shadowOf(application.getSystemService(UiModeManager::class.java))
        assertEquals(UiModeManager.MODE_NIGHT_YES, manager.applicationNightMode)
    }

    @Test
    fun `les couleurs choisies sont gardées, à part de la luminosité`() {
        assertEquals(ColorTheme.CLASSIC, reopened().colors.value)
        choose(ThemeChoice.DARK)

        ColorTheme.entries.forEach { colors ->
            reopened().chooseColors(colors)

            assertEquals(colors, reopened().colors.value)
            assertEquals(ThemeChoice.DARK, reopened().theme.value)
        }
    }

    @Test
    fun `des couleurs retirées de Beef reviennent à Classique`() {
        application.getSharedPreferences("display", Context.MODE_PRIVATE).edit(commit = true) {
            putString("colors", "RETIRED")
        }

        assertEquals(ColorTheme.CLASSIC, reopened().colors.value)
    }
}

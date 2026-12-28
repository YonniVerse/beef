package mg.beef.app.core.data.display

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.theme.ColorTheme

private const val THEME_KEY = "theme"
private const val COLORS_KEY = "colors"

/** Choix gardé sur ce téléphone seulement, même après une déconnexion. Lu avant le premier dessin de l'app. */
class ThemeStore(private val context: Context) {
    private val preferences = context.getSharedPreferences("display", Context.MODE_PRIVATE)
    private val mutableTheme = MutableStateFlow(read())
    val theme: StateFlow<ThemeChoice> = mutableTheme.asStateFlow()

    private val mutableColors = MutableStateFlow(ColorTheme.named(preferences.getString(COLORS_KEY, null)))
    val colors: StateFlow<ColorTheme> = mutableColors.asStateFlow()

    private fun read(): ThemeChoice {
        val kept = preferences.getString(THEME_KEY, null)
        return ThemeChoice.entries.find { it.name == kept } ?: ThemeChoice.PHONE
    }

    fun choose(theme: ThemeChoice) {
        preferences.edit { putString(THEME_KEY, theme.name) }
        // Depuis Android 12, le système dessine l'écran d'ouverture : il doit connaître le choix.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(UiModeManager::class.java).setApplicationNightMode(theme.nightMode)
        }
        mutableTheme.value = theme
    }

    fun chooseColors(colors: ColorTheme) {
        preferences.edit { putString(COLORS_KEY, colors.name) }
        mutableColors.value = colors
    }
}

private val ThemeChoice.nightMode: Int
    get() = when (this) {
        ThemeChoice.PHONE -> UiModeManager.MODE_NIGHT_AUTO
        ThemeChoice.LIGHT -> UiModeManager.MODE_NIGHT_NO
        ThemeChoice.DARK -> UiModeManager.MODE_NIGHT_YES
    }

/** Impose le thème choisi aux ressources d'une activité. Rien à imposer si Beef suit le téléphone. */
fun Configuration.follow(theme: ThemeChoice) {
    val night = when (theme) {
        ThemeChoice.PHONE -> return
        ThemeChoice.LIGHT -> Configuration.UI_MODE_NIGHT_NO
        ThemeChoice.DARK -> Configuration.UI_MODE_NIGHT_YES
    }
    uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
}

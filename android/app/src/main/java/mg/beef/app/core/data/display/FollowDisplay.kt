package mg.beef.app.core.data.display

import android.content.res.Configuration
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import mg.beef.app.core.ui.BeefPalette

val Configuration.isDark: Boolean
    get() = uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

/** Avant le premier dessin de l'app, la fenêtre a déjà le fond du thème choisi. */
fun ComponentActivity.paintWindow(palette: BeefPalette) =
    window.setBackgroundDrawable(palette.paper.toArgb().toDrawable())

/**
 * Recrée l'activité quand la luminosité ou les couleurs changent. Elle rend la page et la saisie, et le plan se dessine
 * dans ses nouvelles couleurs.
 */
fun ComponentActivity.recreateOnDisplayChange(store: ThemeStore) {
    val openedTheme = store.theme.value
    val openedColors = store.colors.value
    // Depuis Android 12, le système la recrée lui-même quand la luminosité change.
    val isThemeOurs = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
    lifecycleScope.launch {
        combine(store.theme, store.colors) { theme, colors ->
            colors != openedColors || (isThemeOurs && theme != openedTheme)
        }.first { hasChanged -> hasChanged }
        recreate()
    }
}

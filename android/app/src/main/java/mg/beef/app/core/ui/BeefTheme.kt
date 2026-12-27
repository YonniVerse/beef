package mg.beef.app.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalBeefPalette = staticCompositionLocalOf { LightPalette }

@Composable
fun BeefTheme(content: @Composable () -> Unit) {
    val isDark = isSystemInDarkTheme()
    val palette = if (isDark) DarkPalette else LightPalette
    CompositionLocalProvider(LocalBeefPalette provides palette) {
        MaterialTheme(colorScheme = palette.toColorScheme(isDark)) {
            CompositionLocalProvider(
                LocalTextStyle provides BeefText.body,
                LocalContentColor provides palette.ink,
                content = content
            )
        }
    }
}

private fun BeefPalette.toColorScheme(isDark: Boolean) = (if (isDark) darkColorScheme() else lightColorScheme()).copy(
    primary = ink,
    onPrimary = paper,
    surface = paper,
    onSurface = ink,
    background = paper,
    onBackground = ink
)

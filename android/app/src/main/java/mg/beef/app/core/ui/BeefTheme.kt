package mg.beef.app.core.ui

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import mg.beef.app.core.ui.theme.ColorTheme

val LocalBeefPalette = staticCompositionLocalOf { ColorTheme.DEFAULT.palette(isDark = false) }

@Composable
fun BeefTheme(theme: ColorTheme = ColorTheme.DEFAULT, content: @Composable () -> Unit) {
    val isDark = isSystemInDarkTheme()
    val palette = theme.palette(isDark)
    CompositionLocalProvider(LocalBeefPalette provides palette) {
        MaterialTheme(colorScheme = palette.toColorScheme(isDark), motionScheme = BeefMotionScheme) {
            CompositionLocalProvider(
                LocalTextStyle provides BeefText.body,
                LocalContentColor provides palette.ink,
                content = content
            )
        }
    }
}

private object BeefMotionScheme : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = BeefMotion.surface()

    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = BeefMotion.state()

    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = BeefMotion.moment()

    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = BeefMotion.fade()

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = BeefMotion.close()

    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = BeefMotion.fade()
}

private fun BeefPalette.toColorScheme(isDark: Boolean) = (if (isDark) darkColorScheme() else lightColorScheme()).copy(
    primary = ink,
    onPrimary = paper,
    primaryContainer = wash,
    onPrimaryContainer = ink,
    inversePrimary = paper,
    secondary = ink,
    onSecondary = paper,
    secondaryContainer = wash,
    onSecondaryContainer = ink,
    tertiary = selected,
    onTertiary = selectedText,
    tertiaryContainer = track,
    onTertiaryContainer = ink
).withBeefSurfaces(this)

private fun ColorScheme.withBeefSurfaces(palette: BeefPalette) = copy(
    surface = palette.paper,
    onSurface = palette.ink,
    surfaceVariant = palette.wash,
    onSurfaceVariant = palette.ink,
    surfaceTint = palette.paper,
    inverseSurface = palette.ink,
    inverseOnSurface = palette.paper,
    background = palette.paper,
    onBackground = palette.ink,
    error = palette.danger,
    onError = palette.paper,
    errorContainer = palette.wash,
    onErrorContainer = palette.danger,
    outline = palette.muted,
    outlineVariant = palette.track,
    scrim = palette.ink,
    surfaceBright = palette.paper,
    surfaceDim = palette.wash,
    surfaceContainer = palette.wash,
    surfaceContainerHigh = palette.track,
    surfaceContainerHighest = palette.track,
    surfaceContainerLow = palette.wash,
    surfaceContainerLowest = palette.paper,
    primaryFixed = palette.selected,
    primaryFixedDim = palette.selected,
    onPrimaryFixed = palette.selectedText,
    onPrimaryFixedVariant = palette.selectedText,
    secondaryFixed = palette.wash,
    secondaryFixedDim = palette.track,
    onSecondaryFixed = palette.ink,
    onSecondaryFixedVariant = palette.ink,
    tertiaryFixed = palette.track,
    tertiaryFixedDim = palette.track,
    onTertiaryFixed = palette.ink,
    onTertiaryFixedVariant = palette.ink
)

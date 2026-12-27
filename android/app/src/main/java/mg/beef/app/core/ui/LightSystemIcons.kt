package mg.beef.app.core.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat

/** Icônes système claires tant que cette page sombre est affichée, même en thème clair. */
@Composable
fun LightSystemIcons() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val hadDarkStatusIcons = controller.isAppearanceLightStatusBars
        val hadDarkNavigationIcons = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        onDispose {
            controller.isAppearanceLightStatusBars = hadDarkStatusIcons
            controller.isAppearanceLightNavigationBars = hadDarkNavigationIcons
        }
    }
}

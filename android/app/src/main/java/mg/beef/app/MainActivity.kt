package mg.beef.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import mg.beef.app.core.ui.BeefTheme
import mg.beef.app.feature.map.ui.MapRoute
import org.maplibre.android.MapLibre

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Fond rose dans les deux thèmes du système : les icônes des barres restent sombres.
        val darkIcons = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = darkIcons, navigationBarStyle = darkIcons)
        MapLibre.getInstance(this)
        setContent { BeefTheme { MapRoute() } }
    }
}

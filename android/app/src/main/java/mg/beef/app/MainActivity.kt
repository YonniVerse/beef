package mg.beef.app

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import mg.beef.app.core.ui.BeefTheme
import mg.beef.app.core.ui.LocalPhotoLoader
import org.maplibre.android.MapLibre

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        displayOverride()?.let(::applyOverrideConfiguration)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val barStyle = if (nightMode == Configuration.UI_MODE_NIGHT_YES) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        MapLibre.getInstance(this)
        val photoLoader = (application as BeefApplication).services.photoLoader
        setContent {
            CompositionLocalProvider(LocalPhotoLoader provides photoLoader) { BeefTheme { BeefApp() } }
        }
    }

    /** À chaque retour dans l'app : ce que les autres ont ajouté arrive. */
    override fun onStart() {
        super.onStart()
        (application as BeefApplication).services.syncScheduler.request()
    }
}

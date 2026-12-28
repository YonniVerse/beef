package mg.beef.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import mg.beef.app.core.data.display.follow
import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.BeefTheme
import mg.beef.app.core.ui.LocalPhotoLoader
import mg.beef.app.feature.order.data.readOrderLink
import mg.beef.app.feature.session.domain.Invitation
import mg.beef.app.feature.session.domain.InviteCode
import org.maplibre.android.MapLibre

class MainActivity : ComponentActivity() {
    private var invitation by mutableStateOf<Invitation?>(null)
    private var openedTheme = ThemeChoice.PHONE

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        openedTheme = (newBase.applicationContext as BeefApplication).themeStore.theme.value
        val display = Configuration().apply {
            // Avant Android 9, une configuration neuve vaut 1 et non « inchangée » : elle réduirait un grand texte.
            fontScale = 0f
            // Depuis Android 12, le système impose le thème : le redire ici garderait un ancien choix.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) follow(openedTheme)
        }
        displayOverride()?.let(display::updateFrom)
        applyOverrideConfiguration(display)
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
        readInvitation(intent, isNew = savedInstanceState == null)
        // Recréée, l'activité garde l'ancienne demande : elle ne se suit qu'une fois.
        if (savedInstanceState == null) readOrder(intent)
        followTheme()
        val photoLoader = (application as BeefApplication).services.photoLoader
        setContent {
            CompositionLocalProvider(LocalPhotoLoader provides photoLoader) { BeefTheme { BeefApp(invitation) } }
        }
    }

    /** Recréée, l'activité rend la page et la saisie comme quand le téléphone change de thème. */
    private fun followTheme() {
        // Depuis Android 12, le système la recrée lui-même quand le thème change.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return
        lifecycleScope.launch {
            (application as BeefApplication).themeStore.theme.first { it != openedTheme }
            recreate()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readInvitation(intent, isNew = true)
        readOrder(intent)
    }

    private fun readOrder(intent: Intent) {
        intent.readOrderLink()?.let { (application as BeefApplication).services.orderLink.value = it }
    }

    /** Le lien vient de l'extérieur : seul un code bien formé en est gardé, et la personne le confirme. */
    private fun readInvitation(intent: Intent, isNew: Boolean) {
        intent.dataString?.let(InviteCode::parse)?.let { invitation = Invitation(it, isNew) }
    }

    /** À chaque retour dans l'app : ce que les autres ont ajouté arrive. */
    override fun onStart() {
        super.onStart()
        (application as BeefApplication).services.syncScheduler.request()
    }
}

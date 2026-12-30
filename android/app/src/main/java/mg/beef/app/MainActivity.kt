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
import mg.beef.app.core.data.display.follow
import mg.beef.app.core.data.display.isDark
import mg.beef.app.core.data.display.paintWindow
import mg.beef.app.core.data.display.recreateOnDisplayChange
import mg.beef.app.core.ui.BeefTheme
import mg.beef.app.core.ui.LocalPhotoLoader
import mg.beef.app.feature.notification.data.readNoticeIds
import mg.beef.app.feature.order.data.readOrderLink
import mg.beef.app.feature.session.domain.Invitation
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.update.data.clearUpdatedNotice
import org.maplibre.android.MapLibre

class MainActivity : ComponentActivity() {
    private var invitation by mutableStateOf<Invitation?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        val theme = (newBase.applicationContext as BeefApplication).themeStore.theme.value
        val display = Configuration().apply {
            // Avant Android 9, une configuration neuve vaut 1 et non « inchangée » : elle réduirait un grand texte.
            fontScale = 0f
            // Depuis Android 12, le système impose le thème : le redire ici garderait un ancien choix.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) follow(theme)
        }
        displayOverride()?.let(display::updateFrom)
        applyOverrideConfiguration(display)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val themeStore = (application as BeefApplication).themeStore
        val colors = themeStore.colors.value
        val isDark = resources.configuration.isDark
        paintWindow(colors.palette(isDark))
        val barStyle = if (isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        MapLibre.getInstance(this)
        readInvitation(intent, isNew = savedInstanceState == null)
        // Recréée, l'activité garde l'ancienne demande : elle ne se suit qu'une fois.
        if (savedInstanceState == null) readNotice(intent)
        recreateOnDisplayChange(themeStore)
        val photoLoader = (application as BeefApplication).services.photoLoader
        setContent {
            CompositionLocalProvider(LocalPhotoLoader provides photoLoader) {
                BeefTheme(colors) { BeefApp(invitation) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readInvitation(intent, isNew = true)
        readNotice(intent)
    }

    /** Rouverte depuis les applications récentes, l'app reçoit encore la notification touchée la veille. */
    private fun readNotice(intent: Intent) {
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        val services = (application as BeefApplication).services
        intent.readOrderLink()?.let { services.orderLink.value = it }
        intent.readNoticeIds()?.let { services.push.openedIds.value = it }
    }

    /** Le lien vient de l'extérieur : seul un code bien formé en est gardé, et la personne le confirme. */
    private fun readInvitation(intent: Intent, isNew: Boolean) {
        intent.dataString?.let(InviteCode::parse)?.let { invitation = Invitation(it, isNew) }
    }

    /** À chaque retour dans l'app : ce que les autres ont ajouté arrive. */
    override fun onStart() {
        super.onStart()
        clearUpdatedNotice()
        val services = (application as BeefApplication).services
        services.syncScheduler.request()
        services.updateManager.checkIfDue()
    }
}

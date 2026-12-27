package mg.beef.app

import android.content.res.Configuration

/** Thème et taille de texte imposés par [DebugStartActivity], sans toucher aux réglages du téléphone. */
object DebugDisplay {
    var isDark: Boolean? = null
    var fontScale: Float? = null
}

fun displayOverride(): Configuration? {
    if (DebugDisplay.isDark == null && DebugDisplay.fontScale == null) return null
    return Configuration().apply {
        DebugDisplay.fontScale?.let { fontScale = it }
        DebugDisplay.isDark?.let {
            uiMode = if (it) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
    }
}

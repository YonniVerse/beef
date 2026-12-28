package mg.beef.app

import android.app.Application
import mg.beef.app.core.data.display.ThemeStore

class BeefApplication : Application() {
    val services by lazy { AppServices(this) }

    /** À part : il se lit avant l'ouverture de chaque activité. */
    val themeStore by lazy { ThemeStore(this) }
}

package mg.beef.app

import android.app.Application

class BeefApplication : Application() {
    val services by lazy { AppServices(this) }
}

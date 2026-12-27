package mg.beef.app

import android.content.res.Configuration
import kotlinx.coroutines.flow.flowOf
import mg.beef.app.feature.outing.domain.OutingRepository
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.SessionRepository

/** Faux services du build debug : rien ne sort du téléphone. */
object AppServices {
    val fakeSession = FakeSessionRepository()
    val sessionRepository: SessionRepository = fakeSession
    val outingRepository = OutingRepository { flowOf(ExampleOutings) }

    fun completePlaces(places: List<Place>): List<Place> = places.map(::withExampleMenu)

    /** Thème et taille de texte imposés par [DebugStartActivity], sans toucher aux réglages du téléphone. */
    var isDark: Boolean? = null
    var fontScale: Float? = null

    fun displayOverride(): Configuration? {
        if (isDark == null && fontScale == null) return null
        return Configuration().apply {
            this@AppServices.fontScale?.let { fontScale = it }
            isDark?.let { uiMode = if (it) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO }
        }
    }
}

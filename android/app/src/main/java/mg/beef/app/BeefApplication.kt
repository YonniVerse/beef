package mg.beef.app

import android.app.Application
import kotlinx.coroutines.Dispatchers
import mg.beef.app.core.ui.PhotoLoader
import mg.beef.app.feature.place.data.EmbeddedPlaceRepository
import mg.beef.app.feature.place.domain.PlaceRepository

/** Objets uniques qui ont besoin des fichiers de l'APK. Les services propres à chaque build sont dans [AppServices]. */
class BeefApplication : Application() {
    val placeRepository: PlaceRepository by lazy {
        EmbeddedPlaceRepository(
            readJson = { assets.open("places.json").bufferedReader().use { it.readText() } },
            complete = AppServices::completePlaces,
            ioDispatcher = Dispatchers.IO
        )
    }
    val photoLoader by lazy { PhotoLoader(assets, Dispatchers.IO) }
}

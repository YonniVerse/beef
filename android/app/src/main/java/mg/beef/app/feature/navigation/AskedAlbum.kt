package mg.beef.app.feature.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation3.runtime.NavKey
import mg.beef.app.feature.outing.ui.AlbumRequest
import mg.beef.app.feature.place.ui.PlaceOpening

/** L'album est dans Sorties : on y va, en fermant le lieu qui le cacherait. */
@Composable
fun OpenAskedAlbum(album: AlbumRequest, opening: PlaceOpening, backStack: MutableList<NavKey>) =
    LaunchedEffect(album.isAsked) {
        if (!album.isAsked) return@LaunchedEffect
        opening.close()
        backStack.switchTo(OutingsKey)
    }

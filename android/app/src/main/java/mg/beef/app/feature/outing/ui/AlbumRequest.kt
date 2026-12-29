package mg.beef.app.feature.outing.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable

/** Une page posée par-dessus a demandé l'album : les onglets l'ouvrent, puis oublient la demande. */
class AlbumRequest(private val asked: MutableState<Boolean>) {
    val isAsked: Boolean get() = asked.value

    fun ask() {
        asked.value = true
    }

    fun onShown() {
        asked.value = false
    }
}

@Composable
fun rememberAlbumRequest(): AlbumRequest = AlbumRequest(rememberSaveable { mutableStateOf(false) })

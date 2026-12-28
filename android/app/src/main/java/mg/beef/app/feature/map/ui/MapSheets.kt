package mg.beef.app.feature.map.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import mg.beef.app.core.ui.PullPanelState
import mg.beef.app.core.ui.rememberPullPanelState
import mg.beef.app.feature.place.domain.Place

/** Ce qui se pose sur le plan : le panneau, la fiche d'un lieu et le champ de recherche. */
@Stable
class MapSheets(val panel: PullPanelState, val search: TextFieldState) {
    val peek = PeekState()
    val searchTouches = MutableInteractionSource()

    /** Hauteur du message posé à la place du panneau tant qu'aucun lieu n'est arrivé, en pixels. */
    var noticeHeight by mutableIntStateOf(0)
        internal set

    /** Mesurée au repos : elle ne bouge ni sous le doigt ni pendant un mouvement. */
    var cover by mutableStateOf(MapCover())
        internal set
    private var touchedIds by mutableStateOf(emptyList<String>())

    /** Retient les lieux touchés ensemble et rend le premier. */
    fun touch(places: List<Place>): String? {
        touchedIds = places.map { it.id }
        return touchedIds.firstOrNull()
    }

    fun countAround(placeId: String): Int = if (placeId in touchedIds) touchedIds.size else 1

    fun after(placeId: String): String = touchedIds[(touchedIds.indexOf(placeId) + 1) % touchedIds.size]
}

@Composable
fun rememberMapSheets(): MapSheets {
    val panel = rememberPullPanelState()
    val search = rememberTextFieldState()
    return remember(panel, search) { MapSheets(panel, search) }
}

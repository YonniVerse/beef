package mg.beef.app.feature.place.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.unit.dp

val CardRadius = 30.dp

/** Position d'une fiche, lue seulement au moment de l'appui : la suivre redessinerait à chaque image du défilement. */
class CardBounds {
    var coordinates: LayoutCoordinates? = null

    fun current(): Rect? = coordinates?.takeIf { it.isAttached }?.boundsInRoot()
}

package mg.beef.app.feature.map.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

/** Pixels du plan que les commandes cachent, de chaque côté. */
data class MapCover(val left: Int = 0, val top: Int = 0, val bottom: Int = 0) {
    /** Milieu de ce qui reste visible sur un plan de cette taille. */
    fun centerOf(width: Float, height: Float) = Offset((left + width) / 2, (top + height - bottom) / 2)

    /** Vrai si le repère posé en [at] se voit en entier. Il monte au-dessus de son point, son nom est dessous. */
    fun showsPin(at: Offset, map: Size, pinHeight: Float): Boolean {
        val side = pinHeight / 2
        val isBeside = at.x < left + side || at.x > map.width - side
        return !isBeside && at.y >= top + pinHeight && at.y <= map.height - bottom - side
    }
}

/** Un lieu est touché à moins de [touch] pixels ; deux lieux à moins de [sameSpot] ne se séparent pas du doigt. */
class TouchReach(val touch: Float, val sameSpot: Float)

/** Le lieu le plus proche du doigt, puis ceux qu'on ne peut pas toucher sans lui. */
fun <T> List<T>.touchedAt(finger: Offset, reach: TouchReach, placeOf: (T) -> Offset): List<T> {
    val near = map { it to placeOf(it) }
        .filter { (_, at) -> (at - finger).getDistance() <= reach.touch }
        .sortedBy { (_, at) -> (at - finger).getDistance() }
    val first = near.firstOrNull()?.second ?: return emptyList()
    return near.filter { (_, at) -> (at - first).getDistance() < reach.sameSpot }.map { (item, _) -> item }
}

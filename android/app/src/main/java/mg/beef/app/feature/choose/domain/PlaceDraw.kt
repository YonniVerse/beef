package mg.beef.app.feature.choose.domain

import kotlin.random.Random
import mg.beef.app.feature.place.domain.Place

/** En dessous, les fiches qui défilent se répètent forcément. */
private const val VARIED_COUNT = 5
private const val VARIED_STEPS = 3

/** Le lieu est choisi avant le mouvement, qui ne fait que le découvrir : [slips] défilent et finissent sur lui. */
data class PlaceDraw(val slips: List<Place>) {
    val winner: Place get() = slips.last()
}

/** [previousId] vient de sortir : il ne ressort pas tout de suite. Rend `null` s'il n'y a rien à tirer. */
fun List<Place>.draw(previousId: String?, slipCount: Int, random: Random): PlaceDraw? {
    val winner = filter { it.id != previousId }.ifEmpty { this }.randomOrNull(random) ?: return null
    return drawTo(winner, slipCount, random)
}

/** Le défilement qui mène à [winner], déjà choisi. */
fun List<Place>.drawTo(winner: Place, slipCount: Int, random: Random): PlaceDraw {
    val slips = ArrayDeque(listOf(winner))
    while (slips.size < slipCount && size > 1) {
        // Deux fiches voisines identiques donneraient l'impression que le défilement s'est arrêté.
        val recent = slips.take(if (size < VARIED_COUNT) 1 else VARIED_STEPS)
        slips.addFirst(filter { it !in recent }.random(random))
    }
    return PlaceDraw(slips)
}

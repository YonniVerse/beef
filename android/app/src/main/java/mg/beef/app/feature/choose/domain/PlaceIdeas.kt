package mg.beef.app.feature.choose.domain

import mg.beef.app.feature.place.domain.Place

private const val SHOWN_IDEAS = 3

/** Ce que l'accueil propose avant qu'on cherche. [toStart] ne sert que si aucune carte n'est entamée. */
class PlaceIdeas(val toResume: List<Place>, val toStart: List<Place>, val wanted: List<Place>)

/** L'ordre reçu, du plus proche au plus loin quand la position est connue, départage les égalités. */
fun List<Place>.findIdeas(): PlaceIdeas {
    val open = filterNot { it.isClosed }
    val unfinished = open.filter { it.isUnfinished }
    val untouched = open.filter { it.countedCount > 0 && it.tastedCount == 0 }
    val toResume = unfinished.sortedBy { it.leftCount }.take(SHOWN_IDEAS)
    // Un lieu déjà montré juste au-dessus ne se répète pas dans les envies.
    val wanted = (open - toResume.toSet()).filter { it.fanIds.isNotEmpty() }.sortedByDescending { it.fanIds.size }
    return PlaceIdeas(
        toResume = toResume,
        toStart = if (unfinished.isEmpty()) untouched.take(SHOWN_IDEAS) else emptyList(),
        wanted = wanted.take(SHOWN_IDEAS)
    )
}

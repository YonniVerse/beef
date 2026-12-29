package mg.beef.app.feature.taste.domain

import kotlin.math.exp
import kotlin.random.Random

/**
 * Tire un lieu : plus il plaît, plus il a de chances, et aucun n'est jamais à zéro. [previousId] vient de sortir, il
 * ne ressort pas tout de suite. Rend `null` s'il n'y a rien à tirer.
 */
fun List<PlaceSuggestion>.drawByTaste(previousId: String?, random: Random): PlaceSuggestion? {
    val candidates = filter { it.place.id != previousId }.ifEmpty { this }
    if (candidates.isEmpty()) return null
    val best = candidates.maxOf { it.score }
    val chances = candidates.map {
        exp((it.score - best) / TasteSettings.DRAW_SPREAD).coerceAtLeast(TasteSettings.SMALLEST_CHANCE)
    }
    var left = random.nextDouble() * chances.sum()
    val index = chances.indexOfFirst { chance ->
        left -= chance
        left < 0
    }
    // Un reste d'arrondi peut dépasser la dernière chance.
    return candidates.getOrElse(index) { candidates.last() }
}

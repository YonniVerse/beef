package mg.beef.app.feature.meal.domain

import kotlin.math.abs
import kotlin.math.roundToInt

private const val FAR_GAP = 2.0

/** À deux, chacun est loin de l'autre : personne n'est à part. */
private const val MIN_TO_STAND_OUT = 3

/** Une personne pendant la révélation. [score] est son goût moyen, vide si elle n'a pas noté. */
data class RevealCard(val userId: String, val name: String, val score: Double?)

/**
 * [favorite] est la personne qui a préféré le repas, si elle est seule en tête. [outsider] est la seule à être loin de
 * toutes les autres.
 */
data class Reveal(
    val cards: List<RevealCard>,
    val average: Double?,
    val favorite: RevealCard?,
    val outsider: RevealCard?,
    val gain: MealGain? = null
)

/** Où se pose un visage : sa note arrondie, son rang parmi les [crowd] personnes de cette note. */
data class Landing(val score: Int, val rank: Int, val crowd: Int)

/** Dans l'ordre d'arrivée : moi, puis de l'avis le plus proche du mien au plus éloigné, qui se fait attendre. */
fun Meal.toReveal(): Reveal {
    val cards = people.map { person ->
        val tastes = ratings.find { it.userId == person.id }?.tastes?.values.orEmpty()
        RevealCard(person.id, person.name, tastes.takeIf { it.isNotEmpty() }?.average())
    }
    val scored = cards.filter { it.score != null }.sortedByDescending { it.score }
    val average = scored.mapNotNull { it.score }.takeIf { it.isNotEmpty() }?.average()
    val mine = cards.find { it.userId == selfId }?.score ?: average ?: 0.0
    return Reveal(
        cards = cards.sortedWith(
            compareBy({ it.userId != selfId }, { it.score != null }, { abs((it.score ?: mine) - mine) })
        ),
        average = average,
        favorite = scored.firstOrNull()?.takeIf { scored.size > 1 && it.score != scored[1].score },
        outsider = scored.outsider(),
        gain = gain
    )
}

/** Vide pour qui n'a pas noté. */
fun Reveal.landings(): List<Landing?> {
    val scores = cards.map { it.score?.roundToInt() }
    return scores.mapIndexed { index, score ->
        score?.let { mark ->
            Landing(mark, rank = scores.take(index).count { it == mark }, crowd = scores.count { it == mark })
        }
    }
}

private fun List<RevealCard>.outsider(): RevealCard? = if (size < MIN_TO_STAND_OUT) {
    null
} else {
    singleOrNull { card -> all { it === card || abs((it.score ?: 0.0) - (card.score ?: 0.0)) >= FAR_GAP } }
}

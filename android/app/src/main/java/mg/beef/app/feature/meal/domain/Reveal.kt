package mg.beef.app.feature.meal.domain

/** Carte retournée pendant la révélation. [score] est le goût moyen de la personne, vide si elle n'a pas noté. */
data class RevealCard(val userId: String, val name: String, val score: Double?)

/** [favorite] est la personne qui a préféré le repas, si elle est seule en tête. */
data class Reveal(
    val cards: List<RevealCard>,
    val average: Double?,
    val favorite: RevealCard?,
    val gain: MealGain? = null
)

/** Ma carte vient en dernier : je connais déjà ma note. */
fun Meal.toReveal(): Reveal {
    val cards = people.sortedBy { it.id == selfId }.map { person ->
        val tastes = ratings.find { it.userId == person.id }?.tastes?.values.orEmpty()
        RevealCard(person.id, person.name, tastes.takeIf { it.isNotEmpty() }?.average())
    }
    val scored = cards.filter { it.score != null }.sortedByDescending { it.score }
    val isLeaderAlone = scored.size > 1 && scored[0].score != scored[1].score
    return Reveal(
        cards = cards,
        average = scored.mapNotNull { it.score }.takeIf { it.isNotEmpty() }?.average(),
        favorite = scored.firstOrNull()?.takeIf { isLeaderAlone },
        gain = gain
    )
}

package mg.beef.app.feature.meal.domain

import kotlinx.serialization.Serializable

const val MAX_SCORE = 5
const val MAX_COMMENT = 1000

/** Note en cours de saisie, gardée à chaque changement jusqu'à son enregistrement. */
@Serializable
data class RatingDraft(
    val tastes: Map<String, Int> = emptyMap(),
    val scores: Map<Criterion, Int> = emptyMap(),
    val comment: String = ""
) {
    fun isComplete(meal: Meal): Boolean =
        meal.myDishes.isNotEmpty() && meal.myDishes.all { it.id in tastes } && meal.mode.criteria.all { it in scores }

    /** Seulement ce que ce repas demande : un plat en trop ferait refuser la note. */
    fun toRating(meal: Meal) = MealRating(
        userId = meal.selfId,
        tastes = meal.myDishes.associate { it.id to tastes.getValue(it.id) },
        scores = meal.mode.criteria.associateWith(scores::getValue),
        comment = comment.trim()
    )

    companion object {
        fun of(rating: MealRating?) =
            if (rating == null) RatingDraft() else RatingDraft(rating.tastes, rating.scores, rating.comment)
    }
}

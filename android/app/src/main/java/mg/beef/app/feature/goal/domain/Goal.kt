package mg.beef.app.feature.goal.domain

enum class GoalPeriod(val code: String) { MONTH("month"), YEAR("year") }

/** Ce que la bande veut atteindre. Le type d'un objectif ne change plus une fois choisi. */
sealed interface GoalPlan {
    /** [isWholeCrewRequired] : seuls comptent les repas où toute la bande était là. */
    data class Outings(val target: Int, val period: GoalPeriod, val isWholeCrewRequired: Boolean) : GoalPlan

    data class Card(val placeId: String) : GoalPlan
}

/** Avancée calculée par le serveur. Après [periodEndsAt], le compte repart de zéro. */
data class GoalProgress(val count: Int, val total: Int, val isAchieved: Boolean, val periodEndsAt: Long? = null) {
    val fraction: Float get() = if (total == 0) 0f else (count.toFloat() / total).coerceAtMost(1f)

    /** Sans réseau, un compte gardé peut être celui d'une période finie. */
    fun at(now: Long): GoalProgress =
        if (periodEndsAt == null || now < periodEndsAt) this else GoalProgress(count = 0, total, isAchieved = false)
}

/** [progress] manque tant que le serveur n'a pas compté : l'objectif vient d'être choisi ou changé ici. */
data class Goal(val id: String, val plan: GoalPlan, val progress: GoalProgress?)

object GoalRules {
    val TARGETS = 1..366
    const val MAX_ACTIVE = 20
}

enum class GoalProblem { ALREADY_FOLLOWED, TOO_MANY }

/** [editedId] : objectif en cours de changement, qui ne se gêne pas lui-même. */
fun List<Goal>.problemOf(plan: GoalPlan, editedId: String? = null): GoalProblem? = when {
    any { it.plan == plan && it.id != editedId } -> GoalProblem.ALREADY_FOLLOWED
    editedId == null && size >= GoalRules.MAX_ACTIVE -> GoalProblem.TOO_MANY
    else -> null
}

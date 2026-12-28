package mg.beef.app.feature.goal.domain

import kotlinx.coroutines.flow.Flow

/** Objectifs de la bande. Tout se choisit sans réseau et part ensuite. */
interface GoalRepository {
    /** Du plus ancien au plus récent. */
    val goals: Flow<List<Goal>>

    /** Heure de la prochaine sortie prévue, vide s'il n'y en a pas. */
    suspend fun nextOutingAt(): Long?

    suspend fun add(plan: GoalPlan)

    suspend fun change(goal: Goal, plan: GoalPlan)

    suspend fun remove(goalId: String)
}

package mg.beef.app.feature.goal.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.queue
import mg.beef.app.core.data.database.requeue
import mg.beef.app.core.data.newId
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.goal.domain.Goal
import mg.beef.app.feature.goal.domain.GoalPlan
import mg.beef.app.feature.goal.domain.GoalRepository

class RoomGoalRepository(
    private val database: BeefDatabase,
    private val scheduler: SyncScheduler,
    private val now: () -> Long
) : GoalRepository {
    // Lu d'un seul bloc : un objectif envoyé quitte la file au moment où il rejoint la liste.
    override val goals: Flow<List<Goal>> = database.invalidationTracker.createFlow("goals", "outbox")
        .map { database.withTransaction { database.readGoals(now()) } }.distinctUntilChanged()

    override suspend fun nextOutingAt(): Long? = database.goals.nextOutingAt(now())

    override suspend fun add(plan: GoalPlan) {
        val id = newId()
        database.queue(EntryKind.ADD_GOAL, id, BeefJson.encodeToString(plan.toNewBody(id)))
        scheduler.request()
    }

    override suspend fun change(goal: Goal, plan: GoalPlan) {
        if (goal.plan == plan) return
        database.withTransaction {
            database.requeue(EntryKind.CHANGE_GOAL, goal.id, BeefJson.encodeToString(plan.toBody()), goal.id)
        }
        scheduler.request()
    }

    /** L'ajout reste dans la file : il a pu arriver sans que la réponse nous parvienne. */
    override suspend fun remove(goalId: String) {
        database.withTransaction {
            database.outbox().removeDependents(goalId)
            database.queue(EntryKind.REMOVE_GOAL, goalId, body = "", goalId)
        }
        scheduler.request()
    }
}

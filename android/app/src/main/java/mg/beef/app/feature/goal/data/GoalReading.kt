package mg.beef.app.feature.goal.data

import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.GoalBody
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.GoalEntity
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.feature.goal.domain.Goal
import mg.beef.app.feature.goal.domain.GoalPeriod
import mg.beef.app.feature.goal.domain.GoalPlan
import mg.beef.app.feature.goal.domain.GoalProgress

private const val OUTING_COUNT = "outing_count"
private const val PLACE_CARD = "place_card"
private val GoalKinds = listOf(EntryKind.ADD_GOAL, EntryKind.CHANGE_GOAL, EntryKind.REMOVE_GOAL)

/**
 * Les objectifs reçus, avec par-dessus ce qui attend dans la file. Un refus n'a donc rien à remettre en place. À
 * appeler dans une transaction.
 */
suspend fun BeefDatabase.readGoals(now: Long): List<Goal> {
    val received = goals.goals().mapNotNull { it.toGoal(now) }.associateBy { it.id }
    return pending.ofKinds(GoalKinds).fold(received, Map<String, Goal>::with).values.sortedBy { it.id }
}

private fun Map<String, Goal>.with(entry: OutboxEntity): Map<String, Goal> = when (entry.kind) {
    EntryKind.REMOVE_GOAL -> minus(entry.subjectId)

    // La réponse à l'ajout s'est perdue, mais l'objectif est peut-être déjà revenu avec son compte.
    EntryKind.ADD_GOAL -> withPlan(entry) { known, plan -> known ?: Goal(entry.subjectId, plan, progress = null) }

    // Retiré par quelqu'un d'autre entre-temps : le serveur le dira.
    else -> withPlan(entry) { known, plan ->
        known?.copy(plan = plan, progress = known.progress?.countedFor(known.plan, plan))
    }
}

private fun Map<String, Goal>.withPlan(entry: OutboxEntity, change: (Goal?, GoalPlan) -> Goal?): Map<String, Goal> {
    val plan = BeefJson.decodeFromString<GoalBody>(entry.body).toPlan()
    val changed = plan?.let { change(get(entry.subjectId), it) }
    return if (changed == null) this else plus(changed.id to changed)
}

/** Changer seulement le nombre voulu garde le compte. Tout autre changement demande un nouveau calcul au serveur. */
private fun GoalProgress.countedFor(before: GoalPlan, after: GoalPlan): GoalProgress? = when {
    before == after -> this

    before is GoalPlan.Outings && after is GoalPlan.Outings && before.copy(target = after.target) == after ->
        copy(total = after.target, isAchieved = count >= after.target)

    else -> null
}

/** Rend `null` pour un type que cette version ne sait pas montrer. */
private fun GoalEntity.toGoal(now: Long): Goal? {
    val plan = GoalBody(null, type, total, period, isWholeCrewRequired, placeId).toPlan() ?: return null
    return Goal(id, plan, GoalProgress(count, total, isAchieved, periodEndsAt).at(now))
}

private fun GoalBody.toPlan(): GoalPlan? {
    val knownPeriod = GoalPeriod.entries.find { it.code == period }
    return when {
        placeId != null -> GoalPlan.Card(placeId)
        target == null || knownPeriod == null -> null
        else -> GoalPlan.Outings(target, knownPeriod, isWholeCrewRequired == true)
    }
}

/** Ce qu'un changement envoie. */
fun GoalPlan.toBody(): GoalBody = when (this) {
    is GoalPlan.Outings ->
        GoalBody(target = target, period = period.code, isWholeCrewRequired = isWholeCrewRequired)

    is GoalPlan.Card -> GoalBody(placeId = placeId)
}

/** Ce qu'un ajout envoie : le même contenu, avec l'identifiant et le type. */
fun GoalPlan.toNewBody(id: String): GoalBody =
    toBody().copy(id = id, type = if (this is GoalPlan.Card) PLACE_CARD else OUTING_COUNT)

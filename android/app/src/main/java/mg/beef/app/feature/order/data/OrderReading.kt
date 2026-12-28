package mg.beef.app.feature.order.data

import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.NewMealPayload
import mg.beef.app.core.data.api.OrderTimesPayload
import mg.beef.app.core.data.api.toEpochMillis
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OrderEntity
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.order.domain.Order

/** Les commandes reçues, corrigées de ce qui attend l'envoi. À lire dans une transaction. */
suspend fun BeefDatabase.readOrders(): List<Order> {
    val selfId = syncState().current()?.userId
    val names = crews().members().associate { it.userId to it.name }
    val aliases = orders.aliases().groupBy({ it.orderId }, { it.id })
    val pending = orders.pending()
    return orders.open().mapNotNull { row ->
        val order = row.order.with(pending) ?: return@mapNotNull null
        val mode = MealMode.entries.find { it.code == order.mode } ?: return@mapNotNull null
        val olderIds = aliases[order.id].orEmpty().toSet()
        Order(
            id = order.id,
            authorId = order.authorId,
            authorName = names[order.authorId],
            placeId = order.placeId,
            placeName = row.placeName,
            mode = mode,
            startedAt = order.startedAt,
            stoppedAt = order.stoppedAt,
            isStopped = order.isStopped,
            isStartedHere = order.authorId == selfId || olderIds.isNotEmpty(),
            aliases = olderIds
        )
    }
}

/** Rend `null` si elle est abandonnée, ou reprise par un repas qui attend son envoi. */
private fun OrderEntity.with(pending: List<OutboxEntity>): OrderEntity? {
    val own = pending.filter { it.subjectId == id }
    val isAbandoned = own.any { it.kind == EntryKind.ABANDON_ORDER }
    if (isAbandoned || pending.any { it.kind == EntryKind.RECORD_MEAL && isTakenBy(it) }) return null
    return own.fold(this) { order, entry -> order.changedBy(entry) }
}

private fun OrderEntity.isTakenBy(entry: OutboxEntity): Boolean =
    BeefJson.decodeFromString<NewMealPayload>(entry.body).orderId == id

private fun OrderEntity.changedBy(entry: OutboxEntity): OrderEntity {
    val times = BeefJson.decodeFromString<OrderTimesPayload>(entry.body)
    val stoppedAt = times.stoppedAt?.toEpochMillis()
    return when {
        entry.kind == EntryKind.CORRECT_ORDER -> copy(
            startedAt = times.startedAt?.toEpochMillis() ?: startedAt,
            stoppedAt = stoppedAt ?: this.stoppedAt,
            isStopped = isStopped || stoppedAt != null
        )

        // Quelqu'un l'a arrêtée avant : le premier arrêt gagne, ici comme sur le serveur.
        isStopped -> this

        else -> copy(stoppedAt = stoppedAt, isStopped = true)
    }
}

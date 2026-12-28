package mg.beef.app.core.sync

import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.MealPayload
import mg.beef.app.core.data.api.NewMealPayload
import mg.beef.app.core.data.api.OrderApi
import mg.beef.app.core.data.api.OrderPayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OrderAliasEntity
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.domain.EntryKind

/** Abandonnée, ou déjà reprise par un repas : quelqu'un a fini avant nous. */
private val FinishedCodes = setOf("order_not_found", "order_closed")

/** Envoie un changement de commande. */
suspend fun OrderApi.send(entry: OutboxEntity): ApiResult<Received> = when (entry.kind) {
    EntryKind.START_ORDER -> start(entry.body).map(Received::Order)

    EntryKind.STOP_ORDER -> stop(entry.subjectId, entry.body).map(Received::Order).orFinished(entry.subjectId)

    EntryKind.CORRECT_ORDER -> correct(entry.subjectId, entry.body).map(Received::Order)

    EntryKind.ABANDON_ORDER ->
        abandon(entry.subjectId).map { Received.OrderGone(entry.subjectId) }.orFinished(entry.subjectId)

    else -> error("Pas un changement de commande : ${entry.kind}")
}

/** Arrêter ou abandonner ce qui est déjà fini n'est pas une erreur : la commande n'est plus à suivre, c'est tout. */
private fun ApiResult<Received>.orFinished(orderId: String): ApiResult<Received> =
    if (this is ApiResult.Refused && code in FinishedCodes) ApiResult.Success(Received.OrderGone(orderId)) else this

/** Réponse à une demande faite pour [askedId]. Deux départs réunis n'en font plus qu'un, et la file suit. */
suspend fun BeefDatabase.receiveOrder(askedId: String, order: OrderPayload) {
    if (order.id != askedId) {
        orders.delete(askedId)
        outbox().replaceId(askedId, order.id)
        mealDrafts().moveToOrder(askedId, order.id)
        orders.moveAliases(askedId, order.id)
        orders.saveAlias(OrderAliasEntity(askedId, order.id))
    }
    orders.save(listOf(order.toRow()))
}

suspend fun BeefDatabase.forgetOrder(orderId: String) {
    outbox().removeDependents(orderId)
    orders.delete(orderId)
}

/** Le repas envoyé a repris sa commande. La réponse ne le dit pas, et l'attendre la ferait réapparaître un instant. */
suspend fun BeefDatabase.closeOrderOf(entry: OutboxEntity, meal: MealPayload) {
    if (entry.kind != EntryKind.RECORD_MEAL) return
    val orderId = BeefJson.decodeFromString<NewMealPayload>(entry.body).orderId ?: return
    orders.link(orders.orderIdOf(orderId) ?: orderId, meal.id)
}

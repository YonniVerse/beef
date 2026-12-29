package mg.beef.app.core.sync

import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.NewRatingPayload
import mg.beef.app.core.data.api.SharePayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.domain.EntryKind

/**
 * Accorde ma note en attente à mes plats, qui ont pu changer : ici, ou chez le serveur. Le goût d'un plat retiré part.
 * S'il en manque un, la note reste dans la file sans partir, jusqu'à ce que je le donne.
 */
suspend fun BeefDatabase.alignRating(mealId: String) {
    val pending = outbox().dependents(mealId)
    val entry = pending.lastOrNull { it.kind == EntryKind.RATE_MEAL } ?: return
    val dishIds = myDishIds(mealId, pending)
    val rating = BeefJson.decodeFromString<NewRatingPayload>(entry.body)
    val tastes = rating.tastes.filter { it.menuItemId in dishIds }
    val isComplete = dishIds.isNotEmpty() && tastes.size == dishIds.size
    outbox().rewrite(entry.position, BeefJson.encodeToString(rating.copy(tastes = tastes)), isComplete)
}

private suspend fun BeefDatabase.myDishIds(mealId: String, pending: List<OutboxEntity>): Set<String> {
    val selfId = syncState().current()?.userId.orEmpty()
    val share = pending.lastOrNull { it.kind == EntryKind.FILL_SHARE && it.subjectId == selfId }
        ?: return mealPages().dishesOf(mealId, selfId).map { it.menuItemId }.toSet()
    return BeefJson.decodeFromString<SharePayload>(share.body).dishes.map { it.menuItemId }.toSet()
}

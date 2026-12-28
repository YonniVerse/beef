package mg.beef.app.core.sync

import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.NewOutingPayload
import mg.beef.app.core.data.api.OutingApi
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.domain.EntryKind

private const val OUTING_NOT_FOUND = "outing_not_found"

suspend fun OutingApi.send(entry: OutboxEntity): ApiResult<Received> = when (entry.kind) {
    EntryKind.ADD_OUTING -> add(entry.body).map(Received::Outing)

    EntryKind.CHANGE_OUTING -> change(entry.outingParent(), entry.body).map(Received::Outing)

    EntryKind.ANSWER_OUTING -> answer(entry.outingParent(), entry.body).map(Received::Outing)

    EntryKind.LINK_OUTING_MEAL -> linkMeal(entry.outingParent(), entry.body).map(Received::Outing)

    EntryKind.DELETE_OUTING -> delete(entry.outingParent()).orGone().map {
        Received.OutingDeleted(entry.outingParent())
    }

    else -> error("Pas une saisie de sortie : ${entry.kind}")
}

/** Déjà annulée, ou jamais arrivée : il n'y a plus rien à faire. Une sortie reprise par un repas est un vrai refus. */
private fun ApiResult<Unit>.orGone(): ApiResult<Unit> =
    if (this is ApiResult.Refused && code == OUTING_NOT_FOUND) ApiResult.Success(Unit) else this

private fun OutboxEntity.outingParent(): String = checkNotNull(parentId) { "Sortie sans identifiant parent" }

/**
 * Rend le nom du lieu, vide s'il est à décider. La base garde la sortie du serveur : le changement refusé n'était que
 * dans la file. Une proposition refusée emporte ce qui la suivait.
 */
suspend fun BeefDatabase.withdrawOuting(entry: OutboxEntity): String? {
    val placeId = if (entry.kind == EntryKind.ADD_OUTING) {
        outbox().removeDependents(entry.subjectId)
        BeefJson.decodeFromString<NewOutingPayload>(entry.body).placeId
    } else {
        plans().outing(entry.outingParent())?.placeId
    }
    return placeId?.let { places().nameOf(it) }
}

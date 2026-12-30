package mg.beef.app.feature.outing.data

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.NewOutingPayload
import mg.beef.app.core.data.api.OutingAnswerPayload
import mg.beef.app.core.data.api.toEpochMillis
import mg.beef.app.core.data.database.MealMemory
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.OutingMemory
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.feature.outing.domain.CalendarMeal
import mg.beef.app.feature.outing.domain.OutingAnswer
import mg.beef.app.feature.outing.domain.PlannedOuting

/** Les sorties reçues, avec par-dessus ce que j'ai changé et qui n'est pas encore parti, dans l'ordre de la file. */
internal fun List<OutingMemory>.withPending(pending: List<OutboxEntity>, selfId: String): List<PlannedOuting> {
    val received = associate { it.outing.id to it.toPlannedOuting() }
    return pending.fold(received) { outings, entry -> outings.with(entry, selfId) }.values.sortedBy { it.plannedAt }
}

private fun Map<String, PlannedOuting>.with(entry: OutboxEntity, selfId: String): Map<String, PlannedOuting> {
    val outing = get(entry.parentId ?: entry.subjectId)
    return when {
        // Déjà reçue, une proposition ne se rejoue pas : seule sa réponse manquait, et un autre a pu la changer.
        entry.kind == EntryKind.ADD_OUTING ->
            this + (entry.subjectId to (outing ?: entry.toProposal(selfId)))

        outing == null -> this

        entry.kind == EntryKind.CHANGE_OUTING -> this + (outing.id to outing.changedBy(entry))

        entry.kind == EntryKind.ANSWER_OUTING -> this + (outing.id to outing.answeredBy(entry, selfId))

        else -> this - outing.id
    }
}

/** Qui propose vient : le serveur l'enregistre en recevant la sortie, on le montre sans l'attendre. */
private fun OutboxEntity.toProposal(selfId: String): PlannedOuting {
    val proposal = BeefJson.decodeFromString<NewOutingPayload>(body)
    return PlannedOuting(
        id = proposal.id,
        authorId = selfId,
        plannedAt = proposal.plannedAt.toEpochMillis().toLocalDateTime(),
        placeId = proposal.placeId,
        answers = mapOf(selfId to OutingAnswer.PRESENT)
    )
}

private fun PlannedOuting.changedBy(entry: OutboxEntity): PlannedOuting {
    val change = BeefJson.decodeFromString<JsonObject>(entry.body)
    return copy(
        plannedAt = change["plannedAt"]?.jsonPrimitive?.content?.toEpochMillis()?.toLocalDateTime() ?: plannedAt,
        placeId = change["placeId"]?.jsonPrimitive?.contentOrNull
    )
}

private fun PlannedOuting.answeredBy(entry: OutboxEntity, selfId: String): PlannedOuting {
    val answer = BeefJson.decodeFromString<OutingAnswerPayload>(entry.body).answer.toOutingAnswer() ?: return this
    return copy(answers = answers + (selfId to answer))
}

private fun OutingMemory.toPlannedOuting() = PlannedOuting(
    id = outing.id,
    authorId = outing.authorId,
    plannedAt = outing.plannedAt.toLocalDateTime(),
    placeId = outing.placeId,
    answers = answers.mapNotNull { row -> row.answer.toOutingAnswer()?.let { row.userId to it } }.toMap()
)

/** Une réponse inconnue de cette version se lit comme une absence de réponse. */
private fun String.toOutingAnswer(): OutingAnswer? = OutingAnswer.entries.find { it.code == this }

internal fun MealMemory.toCalendarMeal(deletedPhotoIds: List<String>) = CalendarMeal(
    id = meal.id,
    placeId = meal.placeId,
    placeName = placeName,
    eatenAt = meal.eatenAt.toLocalDateTime(),
    thumbnailUrl = photos.filterNot { it.id in deletedPhotoIds }.minByOrNull { it.id }?.thumbnailUrl
)

private fun Long.toLocalDateTime(): LocalDateTime =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(this), ZoneId.systemDefault())

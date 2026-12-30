package mg.beef.app.core.sync

import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.GoalApi
import mg.beef.app.core.data.api.GoalPayload
import mg.beef.app.core.data.api.MyTastesPayload
import mg.beef.app.core.data.api.ProfileApi
import mg.beef.app.core.data.api.ProfilePayload
import mg.beef.app.core.data.api.TasteAnswerPayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.domain.EntryKind

private const val GOAL_NOT_FOUND = "goal_not_found"
private const val NOTIFICATION_NOT_FOUND = "notification_not_found"

/** Réponses aux saisies d'objectifs, de notifications et de profil. */
sealed interface PersonalAnswer : Received {
    data class Goal(val goal: GoalPayload) : PersonalAnswer

    data class GoalGone(val goalId: String) : PersonalAnswer

    data class NotificationRead(val id: String) : PersonalAnswer

    data class NotificationsRead(val lastId: String) : PersonalAnswer

    data class NotificationGone(val id: String) : PersonalAnswer

    data class TastesSaved(val userId: String, val answers: List<TasteAnswerPayload>) : PersonalAnswer

    data class Profile(val profile: ProfilePayload) : PersonalAnswer
}

suspend fun GoalApi.send(entry: OutboxEntity): ApiResult<Received> = when (entry.kind) {
    EntryKind.ADD_GOAL -> add(entry.body).map(PersonalAnswer::Goal)

    EntryKind.CHANGE_GOAL -> change(entry.subjectId, entry.body).map(PersonalAnswer::Goal)

    // Quelqu'un l'a retiré avant : c'est ce qu'on voulait.
    EntryKind.REMOVE_GOAL -> remove(entry.subjectId).unlessGone(GOAL_NOT_FOUND) { }
        .map { PersonalAnswer.GoalGone(entry.subjectId) }

    else -> error("Pas une saisie d'objectif : ${entry.kind}")
}

suspend fun ProfileApi.send(entry: OutboxEntity): ApiResult<Received> = when (entry.kind) {
    EntryKind.READ_NOTIFICATION ->
        markRead(entry.subjectId).map<Unit, Received> { PersonalAnswer.NotificationRead(entry.subjectId) }
            // Effacée chez le serveur après 90 jours : il n'y a plus rien à lire.
            .unlessGone(NOTIFICATION_NOT_FOUND) { PersonalAnswer.NotificationGone(entry.subjectId) }

    EntryKind.READ_NOTIFICATIONS ->
        markReadUpTo(entry.body).map { PersonalAnswer.NotificationsRead(entry.subjectId) }

    EntryKind.RENAME_SELF -> rename(entry.body).map(PersonalAnswer::Profile)

    EntryKind.REMOVE_SELF_PHOTO -> removePhoto().map(PersonalAnswer::Profile)

    EntryKind.SWITCH_TOPIC -> switchTopic(entry.body).map(PersonalAnswer::Profile)

    // Le serveur ne renvoie rien : ce qui vient de partir est ce qu'il a gardé.
    EntryKind.SET_TASTES -> saveTastes(entry.body).map {
        PersonalAnswer.TastesSaved(entry.subjectId, BeefJson.decodeFromString<MyTastesPayload>(entry.body).answers)
    }

    else -> error("Pas une saisie de profil : ${entry.kind}")
}

private inline fun <T> ApiResult<T>.unlessGone(code: String, orElse: () -> T): ApiResult<T> =
    if (this is ApiResult.Refused && this.code == code) ApiResult.Success(orElse()) else this

/** À appeler dans la transaction qui retire la saisie de la file. */
suspend fun BeefDatabase.receivePersonal(answer: PersonalAnswer) {
    when (answer) {
        is PersonalAnswer.Goal -> goals.save(answer.goal.toRow())

        is PersonalAnswer.GoalGone -> goals.delete(answer.goalId)

        is PersonalAnswer.NotificationRead -> notifications.markRead(answer.id)

        is PersonalAnswer.NotificationsRead -> notifications.markReadUpTo(answer.lastId)

        is PersonalAnswer.NotificationGone -> notifications.delete(answer.id)

        is PersonalAnswer.TastesSaved ->
            // Le compte a pu changer pendant l'envoi : ses réponses ne doivent pas revenir ici.
            if (syncState().current()?.userId == answer.userId) {
                tastes.replaceAnswersOf(answer.userId, answer.answers.map { it.toRow(answer.userId) })
            }

        is PersonalAnswer.Profile -> {
            profiles.save(answer.profile.toRow())
            profiles.updateMember(answer.profile.id, answer.profile.name, answer.profile.avatarUrl)
        }
    }
}

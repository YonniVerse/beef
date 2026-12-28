package mg.beef.app.feature.notification.domain

import kotlinx.coroutines.flow.Flow

/** Ce dont parle une notification. */
enum class NotificationSubject { MEAL, OUTING, CREW }

enum class NotificationType(val code: String, val subject: NotificationSubject) {
    MEAL_TO_RATE("meal_to_rate", NotificationSubject.MEAL),
    RATINGS_REVEALED("ratings_revealed", NotificationSubject.MEAL),
    PHOTOS_ADDED("photos_added", NotificationSubject.MEAL),
    OUTING_PROPOSED("outing_proposed", NotificationSubject.OUTING),
    OUTING_CHANGED("outing_changed", NotificationSubject.OUTING),
    OUTING_CANCELLED("outing_cancelled", NotificationSubject.OUTING),
    GOAL_ACHIEVED("goal_achieved", NotificationSubject.CREW),
    MEMBER_JOINED("member_joined", NotificationSubject.CREW)
}

/** Ce que l'appui ouvre. */
sealed interface NotificationTarget {
    data class Meal(val mealId: String) : NotificationTarget

    data class Outing(val outingId: String) : NotificationTarget

    data object Crew : NotificationTarget
}

/**
 * [subjectAt] et [placeName] sont l'heure et le lieu du repas ou de la sortie, vides si le téléphone ne les a pas.
 * [target] est vide s'il n'y a rien à ouvrir, comme pour une sortie annulée. Une sortie close par un repas l'ouvre.
 */
data class Notification(
    val id: String,
    val type: NotificationType,
    val subjectId: String,
    val actorId: String?,
    val occurredAt: Long,
    val isRead: Boolean,
    val subjectAt: Long? = null,
    val placeName: String? = null,
    val target: NotificationTarget? = null
)

interface NotificationRepository {
    /** De la plus récente à la plus ancienne, sur 90 jours. */
    val notifications: Flow<List<Notification>>

    suspend fun markRead(id: String)

    /** Tout ce que ce téléphone a reçu. Ce qui arrive ensuite reste non lu. */
    suspend fun markAllRead()

    /** Efface ce qui a plus de 90 jours. */
    suspend fun forgetOld()
}

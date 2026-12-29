package mg.beef.app.feature.notification.ui

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import mg.beef.app.R
import mg.beef.app.feature.meal.ui.dayText
import mg.beef.app.feature.meal.ui.hourText
import mg.beef.app.feature.meal.ui.toLocalDateTime
import mg.beef.app.feature.notification.domain.Notification
import mg.beef.app.feature.notification.domain.NotificationType
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember

private val ShortDay = DateTimeFormatter.ofPattern("d MMMM", Locale.FRENCH)

/** Personne qui a agi, si elle est encore dans la bande. Un nouveau membre est le sujet même de la notification. */
fun Notification.actorIn(crew: Crew): CrewMember? {
    val id = if (type == NotificationType.MEMBER_JOINED) subjectId else actorId
    return crew.members.find { it.id == id }
}

private class Titles(val withName: Int, val alone: Int)

private val NotificationType.titles: Titles
    get() = when (this) {
        NotificationType.MEAL_TO_RATE -> Titles(R.string.notice_meal_to_rate, R.string.notice_meal_to_rate)
        NotificationType.RATINGS_REVEALED -> Titles(R.string.notice_revealed, R.string.notice_revealed)
        NotificationType.PHOTOS_ADDED -> Titles(R.string.notice_photos_by, R.string.notice_photos)
        NotificationType.OUTING_PROPOSED -> Titles(R.string.notice_proposed_by, R.string.notice_proposed)
        NotificationType.OUTING_CHANGED -> Titles(R.string.notice_changed_by, R.string.notice_changed)
        NotificationType.OUTING_CANCELLED -> Titles(R.string.notice_cancelled_by, R.string.notice_cancelled)
        NotificationType.GOAL_ACHIEVED -> Titles(R.string.notice_goal, R.string.notice_goal)
        NotificationType.MEMBER_JOINED -> Titles(R.string.notice_joined_by, R.string.notice_joined)
    }

fun Notification.title(resources: Resources, actor: CrewMember?): String =
    actor?.let { resources.getString(type.titles.withName, it.name) } ?: resources.getString(type.titles.alone)

/** Jamais de note ni de plat : la date et le lieu disent de quoi on parle. */
fun Notification.detail(resources: Resources): String = when (type) {
    NotificationType.MEAL_TO_RATE ->
        mealDetail(resources, R.string.notice_meal_to_rate_detail, R.string.notice_meal_to_rate_detail_at)

    NotificationType.RATINGS_REVEALED ->
        mealDetail(resources, R.string.notice_revealed_detail, R.string.notice_revealed_detail_at)

    NotificationType.PHOTOS_ADDED -> mealDetail(
        resources,
        R.string.notice_photos_detail,
        R.string.notice_photos_detail_at
    )

    NotificationType.OUTING_PROPOSED, NotificationType.OUTING_CHANGED, NotificationType.OUTING_CANCELLED ->
        outingDetail(resources)

    NotificationType.GOAL_ACHIEVED -> resources.getString(R.string.notice_goal_detail)

    NotificationType.MEMBER_JOINED -> resources.getString(R.string.notice_joined_detail)
}

private fun Notification.mealDetail(resources: Resources, @StringRes text: Int, @StringRes textWithPlace: Int): String {
    val day = subjectAt?.toLocalDateTime()?.format(ShortDay) ?: return resources.getString(R.string.notice_meal_gone)
    return placeName?.let { resources.getString(textWithPlace, day, it) } ?: resources.getString(text, day)
}

private fun Notification.outingDetail(resources: Resources): String {
    val moment = subjectAt?.toLocalDateTime() ?: return resources.getString(R.string.notice_outing_gone)
    val (day, hour) = moment.dayText() to moment.hourText()
    val outing = placeName?.let { resources.getString(R.string.notice_outing_detail_at, day, hour, it) }
        ?: resources.getString(R.string.notice_outing_detail, day, hour)
    return if (target == null) resources.getString(R.string.notice_outing_gone_detail, outing) else outing
}

/** « Il y a 20 min », « Hier, 18 h 40 », puis la date seule. */
@Composable
fun Long.agoText(now: Long): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(now - this)
    val moment = toLocalDateTime()
    val today: LocalDate = now.toLocalDateTime().toLocalDate()
    return when {
        minutes < 1 -> stringResource(R.string.notice_just_now)
        minutes < TimeUnit.HOURS.toMinutes(1) -> stringResource(R.string.notice_minutes_ago, minutes.toInt())
        moment.toLocalDate() == today -> stringResource(R.string.notice_today, moment.hourText())
        moment.toLocalDate() == today.minusDays(1) -> stringResource(R.string.notice_yesterday, moment.hourText())
        else -> moment.format(ShortDay)
    }
}

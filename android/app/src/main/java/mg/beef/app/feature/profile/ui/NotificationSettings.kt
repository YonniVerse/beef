package mg.beef.app.feature.profile.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.SwitchRow
import mg.beef.app.feature.notification.domain.AlertState
import mg.beef.app.feature.profile.domain.NotificationTopic

/** Un type coupé n'est plus créé par le serveur : il ne vient ni sur le téléphone, ni dans la liste. */
@Composable
fun NotificationSettings(uiState: ProfileUiState, actions: SettingsActions, modifier: Modifier = Modifier) =
    Section(stringResource(R.string.notifications_title), modifier) {
        AlertStatus(uiState.alerts, actions.onAllowAlerts)
        if (uiState.alerts == AlertState.ALLOWED) {
            SwitchRow(
                label = stringResource(R.string.alerts_silent),
                isOn = uiState.isSilent,
                onChange = actions.onSilence,
                reason = stringResource(R.string.alerts_silent_reason),
                icon = R.drawable.ic_bell_off
            )
            RowDivider()
        }
        val mutedTopics = uiState.mutedTopics
        if (mutedTopics == null) {
            Text(stringResource(R.string.profile_topics_waiting), color = ColorPair.SECONDARY.foreground)
            return@Section
        }
        NotificationTopic.entries.forEachIndexed { index, topic ->
            if (index > 0) RowDivider()
            SwitchRow(
                label = stringResource(topic.label),
                isOn = topic !in mutedTopics,
                onChange = { actions.onSwitch(topic, it) },
                icon = topic.icon
            )
        }
    }

@Composable
private fun AlertStatus(state: AlertState, onAllow: () -> Unit) {
    val (reason, action) = when (state) {
        AlertState.IN_APP_ONLY -> R.string.profile_topics_reason to null
        AlertState.ALLOWED -> R.string.alerts_allowed to null
        AlertState.NOT_ASKED -> R.string.alerts_not_asked to R.string.alerts_allow
        AlertState.REFUSED -> R.string.alerts_refused to R.string.alerts_open_settings
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(reason), color = ColorPair.SECONDARY.foreground)
        action?.let { BeefButton(stringResource(it), onAllow, style = ButtonStyle.QUIET) }
    }
}

@get:StringRes
val NotificationTopic.label: Int
    get() = when (this) {
        NotificationTopic.MEALS_TO_RATE -> R.string.topic_meals_to_rate
        NotificationTopic.RATINGS_REVEALED -> R.string.topic_ratings_revealed
        NotificationTopic.OUTINGS -> R.string.topic_outings
        NotificationTopic.GOALS -> R.string.goals_title_short
        NotificationTopic.MEMBERS -> R.string.topic_members
        NotificationTopic.PHOTOS -> R.string.topic_photos
    }

@get:DrawableRes
private val NotificationTopic.icon: Int
    get() = when (this) {
        NotificationTopic.MEALS_TO_RATE -> R.drawable.ic_edit
        NotificationTopic.RATINGS_REVEALED -> R.drawable.ic_star
        NotificationTopic.OUTINGS -> R.drawable.ic_calendar
        NotificationTopic.GOALS -> R.drawable.ic_target
        NotificationTopic.MEMBERS -> R.drawable.ic_users
        NotificationTopic.PHOTOS -> R.drawable.ic_image
    }

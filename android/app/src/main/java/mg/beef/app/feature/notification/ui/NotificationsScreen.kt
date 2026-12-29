package mg.beef.app.feature.notification.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.notification.domain.Notification
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.MemberFaces

private val UnreadRadius = 30.dp

class NotificationActions(
    val onClose: () -> Unit,
    val onOpen: (Notification) -> Unit,
    val onReadAll: () -> Unit,
    val onOpenSettings: () -> Unit
)

/** [notifications] nul : le téléphone n'a pas encore été lu. */
@Composable
fun NotificationsScreen(notifications: List<Notification>?, crew: Crew, now: Long, actions: NotificationActions) {
    PageFrame(stringResource(R.string.notifications_title), actions.onClose) {
        when {
            notifications == null -> Unit
            notifications.isEmpty() -> NoNotifications(actions.onOpenSettings)
            else -> NotificationList(notifications, crew, now, actions)
        }
    }
}

@Composable
private fun NoNotifications(onOpenSettings: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(22.dp), modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(stringResource(R.string.notifications_empty))
        BeefButton(stringResource(R.string.notifications_choose), onOpenSettings, style = ButtonStyle.QUIET)
    }
}

@Composable
private fun NotificationList(notifications: List<Notification>, crew: Crew, now: Long, actions: NotificationActions) {
    val (read, unread) = notifications.partition { it.isRead }
    LazyColumn(contentPadding = PaddingValues(bottom = 20.dp), modifier = Modifier.fillMaxSize()) {
        if (unread.isNotEmpty()) unreadBlock(unread, crew, now, actions)
        if (read.isNotEmpty()) {
            item(key = "read") { ListTitle(stringResource(R.string.notifications_read)) }
            rows(read, crew, now, actions.onOpen) { Modifier.padding(horizontal = 8.dp) }
        }
    }
}

private fun LazyListScope.unreadBlock(unread: List<Notification>, crew: Crew, now: Long, actions: NotificationActions) {
    item(key = "unread") { ListTitle(pluralStringResource(R.plurals.notifications_unread, unread.size, unread.size)) }
    rows(unread, crew, now, actions.onOpen) { index ->
        Modifier
            .padding(horizontal = 8.dp)
            .clip(blockShape(isFirst = index == 0, isLast = index == unread.lastIndex))
            .background(ColorPair.FIELD.background)
    }
    item(key = "readAll") {
        val text = stringResource(R.string.notifications_read_all)
        TextLink(text, actions.onReadAll, Modifier.padding(horizontal = 20.dp))
    }
}

private fun LazyListScope.rows(
    notifications: List<Notification>,
    crew: Crew,
    now: Long,
    onOpen: (Notification) -> Unit,
    modifierAt: @Composable (Int) -> Modifier
) = itemsIndexed(notifications, key = { _, notification -> notification.id }) { index, notification ->
    NotificationRow(notification, crew, now, { onOpen(notification) }, modifierAt(index), hasDivider = index > 0)
}

/** Les non lues forment un seul bloc, même si chacune est une ligne de la liste. */
private fun blockShape(isFirst: Boolean, isLast: Boolean): RoundedCornerShape {
    val top = if (isFirst) UnreadRadius else 0.dp
    val bottom = if (isLast) UnreadRadius else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
private fun ListTitle(text: String) {
    Text(
        text = text,
        style = BeefText.cardTitle,
        modifier = Modifier.padding(horizontal = 20.dp).padding(top = 14.dp, bottom = 10.dp).semantics { heading() }
    )
}

@Composable
private fun NotificationRow(
    notification: Notification,
    crew: Crew,
    now: Long,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    hasDivider: Boolean = false
) {
    val actor = notification.actorIn(crew)
    val resources = LocalResources.current
    // Sur le fond gris, le texte secondaire clair manquerait de contraste.
    val faded = if (notification.isRead) ColorPair.SECONDARY.foreground else ColorPair.FIELD.foreground
    val ring = if (notification.isRead) ColorPair.BODY.background else ColorPair.FIELD.background
    val unreadLabel = stringResource(R.string.notification_unread_state)
    Column(modifier.fillMaxWidth()) {
        if (hasDivider) RowDivider(Modifier.padding(horizontal = 12.dp))
        // Déjà lue et sans rien à ouvrir, elle ne répond pas à l'appui.
        val canOpen = notification.target != null || !notification.isRead
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { if (!notification.isRead) stateDescription = unreadLabel }
                .clickable(enabled = canOpen, onClick = onOpen)
                .padding(horizontal = 12.dp, vertical = 13.dp)
        ) {
            actor?.let { MemberFaces(listOf(it), crew, ring = ring, size = 46.dp) }
            val moment = notification.occurredAt.agoText(now)
            NotificationText(notification.title(resources, actor), notification.detail(resources), moment, faded)
        }
    }
}

@Composable
private fun NotificationText(title: String, detail: String, moment: String, faded: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = BeefText.label)
        Text(detail)
        Text(moment, color = faded, style = BeefText.small)
    }
}

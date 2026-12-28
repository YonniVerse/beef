package mg.beef.app.feature.map.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.notification.ui.NotificationBell
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.MemberFaces

/** Au-delà, la recherche n'aurait plus la place de son texte. */
private const val SHOWN_FACES = 3

class TopActions(val onOpenCrew: () -> Unit, val onOpenNotifications: () -> Unit)

/** La bande, la recherche et les notifications sur une ligne. En grand texte, la recherche passe dessous. */
@Composable
fun MapTop(
    crew: Crew,
    unreadCount: Int,
    actions: TopActions,
    modifier: Modifier = Modifier,
    search: @Composable (Modifier) -> Unit
) {
    val placed = modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        .padding(horizontal = 16.dp, vertical = 10.dp)
    if (isLargeText()) {
        Column(placed, Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                CrewFaces(crew, actions.onOpenCrew)
                NotificationBell(unreadCount, actions.onOpenNotifications)
            }
            search(Modifier.fillMaxWidth())
        }
    } else {
        Row(placed, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            CrewFaces(crew, actions.onOpenCrew)
            search(Modifier.weight(1f))
            NotificationBell(unreadCount, actions.onOpenNotifications)
        }
    }
}

@Composable
private fun CrewFaces(crew: Crew, onOpen: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .pressable(onOpen)
            .semantics { contentDescription = crew.name }
            .shadow(6.dp, RoundedCornerShape(24.dp))
            .background(ColorPair.BODY.background)
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .padding(horizontal = 7.dp)
    ) { MemberFaces(crew.members.take(SHOWN_FACES), crew) }
}

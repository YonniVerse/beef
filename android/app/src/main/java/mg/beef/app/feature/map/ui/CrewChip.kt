package mg.beef.app.feature.map.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.nameLines
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.notification.ui.NotificationBell
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.MemberFaces

/** La bande et ses notifications, en haut des deux onglets. */
@Composable
fun CrewChips(
    crew: Crew,
    status: CrewStatus,
    onOpenCrew: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = modifier.fillMaxWidth()) {
        // Un long nom de bande ne pousse pas la cloche dehors.
        Box(Modifier.weight(1f).padding(end = 12.dp)) { CrewChip(crew, status.isOffline, onOpenCrew) }
        NotificationBell(status.unreadCount, onOpenNotifications)
    }
}

@Composable
private fun CrewChip(crew: Crew, isOffline: Boolean, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .pressable(onOpen)
            .shadow(6.dp, RoundedCornerShape(24.dp))
            .background(ColorPair.BODY.background)
            .heightIn(min = 48.dp)
            .padding(start = 7.dp, end = 18.dp, top = 6.dp, bottom = 6.dp)
    ) {
        MemberFaces(crew.members, crew)
        Column {
            Text(crew.name, style = BeefText.label, maxLines = nameLines(), overflow = TextOverflow.Ellipsis)
            if (isOffline) {
                Text(
                    text = stringResource(R.string.crew_offline),
                    color = ColorPair.SECONDARY.foreground,
                    style = BeefText.small,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
    }
}

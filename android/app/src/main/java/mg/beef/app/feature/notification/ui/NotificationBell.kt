package mg.beef.app.feature.notification.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.pressable

private const val MAX_WRITTEN = 99
private val CounterShape = RoundedCornerShape(12.dp)

/** Cloche posée sur la carte, avec le nombre de notifications non lues dans une pastille discrète. */
@Composable
fun NotificationBell(unreadCount: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val spoken = pluralStringResource(R.plurals.notifications_bell, unreadCount, unreadCount)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .pressable(onOpen)
            .semantics { contentDescription = spoken }
            .shadow(6.dp, RoundedCornerShape(24.dp))
            .background(ColorPair.BODY.background)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .padding(start = 12.dp, end = if (unreadCount > 0) 10.dp else 12.dp)
    ) {
        Icon(painterResource(R.drawable.ic_bell), contentDescription = null, tint = ColorPair.BODY.foreground)
        if (unreadCount > 0) UnreadCounter(unreadCount)
    }
}

@Composable
private fun UnreadCounter(unreadCount: Int) {
    val written = if (unreadCount > MAX_WRITTEN) "$MAX_WRITTEN+" else unreadCount.toString()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clearAndSetSemantics { }
            .background(ColorPair.BUTTON.background, CounterShape)
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = written,
            color = ColorPair.BUTTON.foreground,
            style = BeefText.badge.copy(fontFeatureSettings = "tnum")
        )
    }
}

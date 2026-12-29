package mg.beef.app.feature.map.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mg.beef.app.feature.session.domain.Crew

/** La bande et les notifications en haut, comme sur Sorties ; la recherche dessous pour garder toute sa place. */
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
    Column(placed, Arrangement.spacedBy(10.dp)) {
        // L'état hors ligne est déjà annoncé par HomeNote sur le plan.
        CrewChips(crew, CrewStatus(unreadCount = unreadCount), actions.onOpenCrew, actions.onOpenNotifications)
        search(Modifier.fillMaxWidth())
    }
}

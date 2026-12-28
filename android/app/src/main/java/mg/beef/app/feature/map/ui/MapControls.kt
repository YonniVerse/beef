package mg.beef.app.feature.map.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.isWideWindow
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.session.domain.Crew

/** Une fiche entière et ses marges ; le plan garde le reste. */
private val WideCardsWidth = 446.dp
private const val VEIL_ALPHA = 0.88f

/** Pixels du plan que les commandes cachent, de chaque côté. */
data class MapCover(val left: Int = 0, val top: Int = 0, val bottom: Int = 0)

/**
 * Ce qui se pose sur le plan. Couché, les fiches et la mention du plan se rangent côte à côte : empilées, elles
 * couvriraient la recherche. [onCover] reçoit chaque changement de la zone cachée.
 */
@Composable
fun BoxScope.MapControls(
    onCover: ((MapCover) -> MapCover) -> Unit,
    top: @Composable (Modifier) -> Unit,
    cards: @Composable () -> Unit,
    dock: @Composable () -> Unit
) {
    val isWide = isWideWindow()
    val coverBottom = Modifier.onSizeChanged { size -> onCover { it.copy(bottom = size.height) } }
    LaunchedEffect(isWide) { if (!isWide) onCover { it.copy(left = 0) } }
    StatusBarVeil()
    top(Modifier.onSizeChanged { size -> onCover { it.copy(top = size.height) } })
    if (isWide) {
        Column(Modifier.align(Alignment.BottomCenter)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
                val coverLeft = Modifier.onSizeChanged { size -> onCover { it.copy(left = size.width) } }
                Box(coverLeft.width(WideCardsWidth)) { cards() }
                val end = WindowInsets.safeDrawing.only(WindowInsetsSides.End)
                MapAttribution(Modifier.windowInsetsPadding(end).padding(end = 16.dp))
            }
            Box(coverBottom) { dock() }
        }
    } else {
        Column(Modifier.align(Alignment.BottomCenter).then(coverBottom)) {
            MapAttribution(Modifier.padding(start = 16.dp))
            cards()
            dock()
        }
    }
}

/** Sans lui, les noms du plan se mêlent à l'heure et à la batterie. */
@Composable
fun StatusBarVeil(modifier: Modifier = Modifier) {
    val color = ColorPair.BODY.background.copy(alpha = VEIL_ALPHA)
    Spacer(modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(color))
}

/** La bande et les notifications au-dessus ; la recherche et l'ajout dessous, où le champ a sa largeur. */
@Composable
fun TopControls(crew: Crew, unreadCount: Int, actions: TopActions, modifier: Modifier = Modifier) {
    val placed = modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        .padding(horizontal = 16.dp, vertical = 10.dp)
    val chips = @Composable { CrewChips(crew, unreadCount, actions.onOpenCrew, actions.onOpenNotifications) }
    if (isWideWindow()) {
        Row(placed, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { chips() }
            SearchRow(actions, Modifier.weight(1f))
        }
    } else {
        Column(placed, Arrangement.spacedBy(10.dp)) {
            chips()
            SearchRow(actions)
        }
    }
}

@Composable
private fun SearchRow(actions: TopActions, modifier: Modifier = Modifier) {
    Row(modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        SearchChip(actions.onSearch, Modifier.weight(1f))
        RoundButton(R.drawable.ic_add, stringResource(R.string.add_place_title), actions.onAdd)
    }
}

/** Ressemble à un champ, mais ouvre la page où l'on tape. */
@Composable
private fun SearchChip(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .pressable(onOpen)
            .shadow(6.dp, RoundedCornerShape(24.dp))
            .background(ColorPair.BODY.background)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp)
    ) {
        Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = ColorPair.BODY.foreground)
        Text(stringResource(R.string.search_action), style = BeefText.label)
    }
}

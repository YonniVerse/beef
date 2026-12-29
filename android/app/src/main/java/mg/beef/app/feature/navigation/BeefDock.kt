package mg.beef.app.feature.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.focusRing
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.core.ui.isWideWindow
import mg.beef.app.core.ui.pressableScale
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.ui.OrderStrip

/** Largeur de la barre, pour une part de commande en cours. */
private const val DOCK_SHARE = 1.4f

/** Barre du bas. [isOnTint] la rend transparente sur une page teintée par une photo. */
@Composable
fun BeefDock(
    current: NavKey,
    onSelect: (NavKey) -> Unit,
    onRateMeal: () -> Unit,
    modifier: Modifier = Modifier,
    isOnTint: Boolean = false
) {
    val background = if (isOnTint) Color.Transparent else ColorPair.BODY.background
    // Sans le clavier : il changerait la zone visible du plan et couperait ses mouvements.
    val bars = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val inner = modifier
        .fillMaxWidth()
        .background(background)
        .windowInsetsPadding(bars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
        .padding(horizontal = 16.dp, vertical = 14.dp)
    val button: @Composable (Modifier) -> Unit = {
        val style = if (isOnTint) ButtonStyle.ON_TINT else ButtonStyle.MAIN
        BeefButton(stringResource(R.string.rate_meal_action), onRateMeal, it, style = style)
    }
    if (isLargeText() && !isWideWindow()) {
        Column(inner, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Tabs(current, onSelect, isOnTint)
            button(Modifier)
        }
    } else {
        Row(inner, Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Tabs(current, onSelect, isOnTint)
            button(Modifier.weight(1f))
        }
    }
}

/**
 * L'attente d'un pote et la commande en cours au-dessus de la barre ; couché, à côté d'elle, pour laisser la hauteur à
 * l'écran.
 */
@Composable
fun HomeDock(
    orders: List<Order>,
    onOpenOrders: () -> Unit,
    waiting: (@Composable () -> Unit)? = null,
    update: (@Composable () -> Unit)? = null,
    dock: @Composable (Modifier) -> Unit
) {
    if (!isWideWindow() || (orders.isEmpty() && waiting == null)) {
        Column {
            update?.invoke()
            waiting?.invoke()
            OrderStrip(orders, onOpenOrders)
            dock(Modifier)
        }
        return
    }
    if (isLargeText()) {
        // À côté de la barre, une phrase prendrait quatre lignes.
        Column(Modifier.background(ColorPair.BODY.background)) {
            update?.invoke()
            Row(verticalAlignment = Alignment.Bottom) {
                waiting?.let { Box(Modifier.weight(1f)) { it() } }
                if (orders.isNotEmpty()) OrderStrip(orders, onOpenOrders, Modifier.weight(1f))
            }
            dock(Modifier)
        }
        return
    }
    val sides = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    Row(Modifier.background(ColorPair.BODY.background)) {
        Column(Modifier.weight(1f).consumeWindowInsets(sides.only(WindowInsetsSides.End))) {
            update?.invoke()
            waiting?.invoke()
            OrderStrip(orders, onOpenOrders)
        }
        dock(Modifier.weight(DOCK_SHARE).consumeWindowInsets(sides.only(WindowInsetsSides.Start)))
    }
}

@Composable
private fun Tabs(current: NavKey, onSelect: (NavKey) -> Unit, isOnTint: Boolean) {
    Row(Modifier.selectableGroup(), Arrangement.spacedBy(6.dp)) {
        Destination.entries.forEach { destination ->
            Tab(stringResource(destination.label), destination.key == current, isOnTint) { onSelect(destination.key) }
        }
    }
}

@Composable
private fun Tab(label: String, isSelected: Boolean, isOnTint: Boolean, onClick: () -> Unit) {
    val colors = if (isSelected) ColorPair.FIELD else ColorPair.SECONDARY
    val fill = when {
        !isSelected -> Color.Transparent
        isOnTint -> TintedPage.selectedTab
        else -> colors.background
    }
    val interactions = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .pressableScale(interactions)
            .clip(RoundedCornerShape(20.dp))
            .background(fill)
            .selectable(
                selected = isSelected,
                role = Role.Tab,
                interactionSource = interactions,
                indication = null,
                onClick = onClick
            )
            .focusRing(
                interactions,
                if (isOnTint) TintedPage.text else colors.foreground,
                RoundedCornerShape(20.dp)
            )
            .heightIn(min = 58.dp)
            .widthIn(min = 74.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, color = if (isOnTint) TintedPage.text else colors.foreground, style = BeefText.tab, maxLines = 1)
    }
}

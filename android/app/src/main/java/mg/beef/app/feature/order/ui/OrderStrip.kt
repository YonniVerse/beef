package mg.beef.app.feature.order.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.nameLines
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.order.domain.Order

private val StripShape = RoundedCornerShape(24.dp)
private val EntranceShift = 24.dp

/** Le seul signe d'une commande en cours, juste au-dessus de la barre. Absent, il ne prend aucune place. */
@Composable
fun OrderStrip(orders: List<Order>, onOpen: () -> Unit, modifier: Modifier = Modifier, isOnTint: Boolean = false) {
    val background = if (isOnTint) Color.Transparent else ColorPair.BODY.background
    val sides = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)
    val shift = with(LocalDensity.current) { EntranceShift.roundToPx() }
    val isMotionAllowed = BeefMotion.isAllowed()
    AnimatedContent(
        targetState = orders,
        contentKey = { it.isEmpty() },
        transitionSpec = {
            if (isMotionAllowed) {
                (slideInVertically(BeefMotion.surface()) { shift } + fadeIn(BeefMotion.surface())) togetherWith
                    (slideOutVertically(BeefMotion.close()) { shift } + fadeOut(BeefMotion.close()))
            } else {
                fadeIn(BeefMotion.fade()) togetherWith fadeOut(BeefMotion.quick())
            }
        },
        label = "OrderStrip",
        modifier = modifier.fillMaxWidth().background(background).windowInsetsPadding(sides)
    ) { shown ->
        if (shown.isNotEmpty()) StripContent(shown, onOpen, isOnTint)
    }
}

@Composable
private fun StripContent(orders: List<Order>, onOpen: () -> Unit, isOnTint: Boolean) {
    val single = orders.singleOrNull()
    val text = if (isOnTint) TintedPage.text else ColorPair.FIELD.foreground
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .fillMaxWidth()
            .pressable(onOpen)
            .background(if (isOnTint) TintedPage.selectedTab else ColorPair.FIELD.background, StripShape)
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp)
    ) {
        if (single != null) {
            val state = rememberOrderState(single)
            StripLine(state.line?.let { stringResource(it, single.placeName) } ?: single.placeName, text)
            OrderEnd(single, state, text)
        } else {
            val title = pluralStringResource(R.plurals.order_count, orders.size, orders.size)
            val names = orders.joinToString { it.placeName }
            StripLine(stringResource(R.string.place_kind_and_address, title, names), text)
            Text(stringResource(R.string.order_see), color = text, style = BeefText.action)
        }
    }
}

/** Le plan passe d'abord : une seule ligne, même en grand texte. */
@Composable
private fun RowScope.StripLine(text: String, color: Color) = Text(
    text = text,
    modifier = Modifier.weight(1f),
    color = color,
    style = BeefText.label,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis
)

/** Ce que la personne doit faire. [detail] et [line] manquent quand le chrono tourne : il suffit. */
private enum class OrderState(@get:StringRes val detail: Int? = null, @get:StringRes val line: Int? = null) {
    RUNNING,
    FORGOTTEN(R.string.order_still_running, R.string.order_still_running_at),
    STOPPED(R.string.order_to_finish, R.string.order_to_finish_at)
}

@Composable
private fun rememberOrderState(order: Order): OrderState {
    val now = rememberNow()
    val isForgotten by remember(order) { derivedStateOf { order.isForgotten(now.value) } }
    return when {
        order.isStopped -> OrderState.STOPPED
        isForgotten -> OrderState.FORGOTTEN
        else -> OrderState.RUNNING
    }
}

/** Le lieu, où en est la commande, puis le temps ou ce qu'il reste à faire. */
@Composable
fun RowScope.OrderLine(order: Order, color: Color) {
    val state = rememberOrderState(order)
    val detail = state.detail?.let { stringResource(it) } ?: order.startSentence()
    Column(Modifier.weight(1f)) {
        val name = order.placeName
        Text(name, color = color, style = BeefText.action, maxLines = nameLines(), overflow = TextOverflow.Ellipsis)
        Text(detail, color = color, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    OrderEnd(order, state, color)
}

@Composable
private fun OrderEnd(order: Order, state: OrderState, color: Color) = when (state) {
    OrderState.RUNNING -> OrderClock(order, color, BeefText.rating)
    OrderState.FORGOTTEN -> Text(stringResource(R.string.order_check), color = color, style = BeefText.action)
    OrderState.STOPPED -> Text(stringResource(R.string.order_rate), color = color, style = BeefText.action)
}

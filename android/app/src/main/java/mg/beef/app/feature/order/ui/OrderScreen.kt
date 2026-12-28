package mg.beef.app.feature.order.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.confirm
import mg.beef.app.feature.crew.ui.ConfirmDialog
import mg.beef.app.feature.crew.ui.DialogChoice
import mg.beef.app.feature.order.domain.Order

/** Une commande : le temps qui passe, la durée à donner si elle a été oubliée, ou le repas à noter. */
@Composable
fun OrderScreen(order: Order, actions: OrderActions) {
    val now = rememberNow()
    val isForgotten by remember(order) { derivedStateOf { order.isForgotten(now.value) } }
    var isCorrecting by rememberSaveable { mutableStateOf(false) }
    var isAbandoning by rememberSaveable { mutableStateOf(false) }
    if (isCorrecting) {
        BackHandler { isCorrecting = false }
        OrderTimesScreen(order, onClose = { isCorrecting = false }) { startedAt, stoppedAt ->
            actions.onCorrect(startedAt, stoppedAt)
            isCorrecting = false
        }
        return
    }
    val others: @Composable ColumnScope.() -> Unit = {
        QuietButton(R.string.order_correct) { isCorrecting = true }
        QuietButton(R.string.order_abandon) { isAbandoning = true }
    }
    when {
        order.isStopped -> StoppedOrder(order, actions, others)
        isForgotten -> ForgottenOrder(order, actions, others)
        else -> RunningOrder(order, actions, others)
    }
    if (isAbandoning) AbandonDialog(onDismiss = { isAbandoning = false }, onAbandon = actions.onAbandon)
}

@Composable
private fun RunningOrder(order: Order, actions: OrderActions, others: @Composable ColumnScope.() -> Unit) {
    val haptics: HapticFeedback = LocalHapticFeedback.current
    val serve = {
        haptics.confirm()
        actions.onServed()
    }
    PageFrame(order.placeName, actions.onClose, action = {
        BeefButton(stringResource(R.string.order_served), serve)
    }) {
        OrderBody(order) {
            OrderClock(order, ColorPair.BODY.foreground, BeefText.brand)
            others()
        }
    }
}

/** Arrêtée, ici ou par quelqu'un d'autre : son repas reste à noter. */
@Composable
private fun StoppedOrder(order: Order, actions: OrderActions, others: @Composable ColumnScope.() -> Unit) {
    PageFrame(order.placeName, actions.onClose, action = {
        BeefButton(stringResource(R.string.order_record), actions.onRecordMeal)
    }) {
        OrderBody(order) {
            Text(order.endSentence(), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            order.waitMinutes?.let { Text(stringResource(R.string.fact_wait, it), style = BeefText.cardTitle) }
            others()
        }
    }
}

@Composable
fun OrderBody(order: Order, content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(order.startSentence(), color = ColorPair.SECONDARY.foreground)
            order.authorName?.let {
                Text(stringResource(R.string.order_author, it), color = ColorPair.SECONDARY.foreground)
            }
        }
        content()
    }
}

@Composable
private fun QuietButton(text: Int, onClick: () -> Unit) =
    BeefButton(stringResource(text), onClick, style = ButtonStyle.QUIET)

@Composable
private fun AbandonDialog(onDismiss: () -> Unit, onAbandon: () -> Unit) = ConfirmDialog(
    title = R.string.order_abandon_title,
    reason = R.string.order_abandon_reason,
    main = DialogChoice(R.string.order_abandon, onAbandon),
    other = DialogChoice(R.string.order_abandon_cancel, onDismiss),
    onDismiss = onDismiss
)

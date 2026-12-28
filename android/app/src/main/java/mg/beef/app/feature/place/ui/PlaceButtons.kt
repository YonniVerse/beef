package mg.beef.app.feature.place.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.feature.order.ui.OrderStartSheet
import mg.beef.app.feature.place.domain.Place

private val ButtonSpace = 10.dp

/** Le repas d'abord, la commande à côté ; dessous si le texte est grand. */
@Composable
fun PlaceButtons(place: Place, hasOrder: Boolean, actions: PlaceActions, modifier: Modifier = Modifier) {
    var isStarting by rememberSaveable { mutableStateOf(false) }
    val record: @Composable (Modifier) -> Unit = {
        // Fermé, un lieu n'accueille plus que d'anciens repas.
        val style = if (place.isClosed) ButtonStyle.QUIET_ON_TINT else ButtonStyle.ON_TINT
        BeefButton(stringResource(R.string.record_meal_here), actions.onRecordMeal, it, style = style)
    }
    val order: @Composable (Modifier) -> Unit = {
        if (hasOrder) {
            OrderButton(R.string.order_open, R.string.order_open_spoken, actions.onOpenOrder, it)
        } else if (!place.isClosed && !place.isHidden) {
            OrderButton(R.string.order_start, R.string.order_start_spoken, { isStarting = true }, it)
        }
    }
    if (isLargeText()) {
        Column(modifier, Arrangement.spacedBy(ButtonSpace)) {
            record(Modifier)
            order(Modifier)
        }
    } else {
        Row(modifier, Arrangement.spacedBy(ButtonSpace), Alignment.CenterVertically) {
            record(Modifier.weight(1f))
            order(Modifier.width(IntrinsicSize.Max))
        }
    }
    if (!isStarting) return
    OrderStartSheet(onDismiss = { isStarting = false }) { mode ->
        isStarting = false
        actions.onStartOrder(mode)
    }
}

/** Le texte est court pour tenir à côté ; TalkBack lit la phrase entière. */
@Composable
private fun OrderButton(text: Int, spoken: Int, onClick: () -> Unit, modifier: Modifier) {
    val description = stringResource(spoken)
    BeefButton(
        text = stringResource(text),
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = description },
        style = ButtonStyle.QUIET_ON_TINT
    )
}

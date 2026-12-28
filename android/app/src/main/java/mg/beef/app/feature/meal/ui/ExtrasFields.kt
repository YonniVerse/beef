package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import mg.beef.app.R
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.Stepper
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealExtras
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.menu.domain.parsePrice

private const val WAIT_STEP = 5
private const val MAX_WAIT = 600
private const val AMOUNT_LENGTH = 11

/** Attente, frais et endroit : tout est facultatif. */
@Composable
fun ExtrasFields(
    draft: MealDraft,
    spotName: String?,
    onChange: ((MealDraft) -> MealDraft) -> Unit,
    onPickSpot: () -> Unit
) {
    val extras = draft.extras
    val change = { edit: (MealExtras) -> MealExtras -> onChange { it.copy(extras = edit(it.extras)) } }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Stepper(
            label = stringResource(R.string.extras_wait_label),
            value = extras.waitMinutes?.let { stringResource(R.string.extras_wait_value, it) }
                ?: stringResource(R.string.extras_unknown),
            // Sous zéro, on revient à « je ne sais pas ».
            onLess = {
                change { it.copy(waitMinutes = it.waitMinutes?.minus(WAIT_STEP)?.takeIf { left -> left >= 0 }) }
            },
            onMore = {
                change { it.copy(waitMinutes = ((it.waitMinutes ?: 0) + WAIT_STEP).coerceAtMost(MAX_WAIT)) }
            }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AmountField(extras.packagingFee, R.string.extras_packaging_label, Modifier.weight(1f)) { fee ->
                change { it.copy(packagingFee = fee) }
            }
            if (draft.mode == MealMode.DELIVERY) {
                AmountField(extras.deliveryFee, R.string.extras_delivery_label, Modifier.weight(1f)) { fee ->
                    change { it.copy(deliveryFee = fee) }
                }
            }
        }
        PickedValue(
            label = stringResource(R.string.extras_spot_label),
            value = spotName,
            missing = stringResource(R.string.extras_spot_missing),
            onPick = onPickSpot
        )
        Text(stringResource(R.string.extras_optional), color = ColorPair.SECONDARY.foreground)
    }
}

/** Un montant illisible compte comme absent. */
@Composable
private fun AmountField(amount: Long?, label: Int, modifier: Modifier, onChange: (Long?) -> Unit) {
    val typed = rememberTextFieldState(amount?.toString().orEmpty())
    val currentOnChange by rememberUpdatedState(onChange)
    LaunchedEffect(typed) {
        snapshotFlow { typed.text.toString() }.drop(1).collect { currentOnChange(parsePrice(it)) }
    }
    BeefField(
        state = typed,
        label = stringResource(label),
        maxLength = AMOUNT_LENGTH,
        onSubmit = { },
        modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

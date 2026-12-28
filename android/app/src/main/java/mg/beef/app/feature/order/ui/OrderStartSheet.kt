package mg.beef.app.feature.order.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.ui.label

/** Deuxième et dernier geste du départ. Sur place, il n'y a pas de chrono. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderStartSheet(onDismiss: () -> Unit, onStart: (MealMode) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp),
        containerColor = ColorPair.BODY.background,
        contentColor = ColorPair.BODY.foreground
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.verticalScroll(
                rememberScrollState()
            ).padding(horizontal = 20.dp).padding(bottom = 22.dp)
        ) {
            Text(stringResource(R.string.order_ask), Modifier.semantics { heading() }, style = BeefText.sheetTitle)
            Text(stringResource(R.string.order_ask_reason), color = ColorPair.SECONDARY.foreground)
            listOf(MealMode.TAKEAWAY, MealMode.DELIVERY).forEach { mode ->
                BeefButton(stringResource(mode.label), { onStart(mode) }, style = ButtonStyle.QUIET)
            }
        }
    }
}

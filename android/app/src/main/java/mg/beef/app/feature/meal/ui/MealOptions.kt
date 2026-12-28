package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.canDelete
import mg.beef.app.feature.meal.domain.canLeave

/** Ce qui se fait rarement, en bas de page. Un geste que le serveur refuserait n'est pas proposé. */
@Composable
fun MealOptions(meal: Meal, viewModel: MealViewModel, onOpenPlace: (String) -> Unit, onCorrect: () -> Unit) {
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        QuietButton(R.string.outing_open_place) { onOpenPlace(meal.placeId) }
        if (meal.self != null) QuietButton(R.string.facts_open, onCorrect)
        if (meal.canLeave) QuietButton(R.string.presence_leave) { viewModel.setPresence(isPresent = false) }
        if (meal.canDelete) QuietButton(R.string.meal_delete) { isDeleting = true }
    }
    if (isDeleting) DeleteDialog(onDismiss = { isDeleting = false }, onDelete = viewModel::delete)
}

@Composable
private fun QuietButton(text: Int, onClick: () -> Unit) =
    BeefButton(stringResource(text), onClick, style = ButtonStyle.QUIET)

@Composable
private fun DeleteDialog(onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BeefButton(stringResource(R.string.meal_delete), onDelete)
                BeefButton(stringResource(R.string.meal_delete_cancel), onDismiss, style = ButtonStyle.QUIET)
            }
        },
        title = { Text(stringResource(R.string.meal_delete_title), style = BeefText.sheetTitle) },
        text = { Text(stringResource(R.string.meal_delete_reason), style = BeefText.body) },
        containerColor = ColorPair.BODY.background,
        titleContentColor = ColorPair.BODY.foreground,
        textContentColor = ColorPair.BODY.foreground
    )
}

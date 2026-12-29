package mg.beef.app.feature.meal.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ConfirmDialog
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.canDelete
import mg.beef.app.feature.meal.domain.canLeave

/** Ce qui se fait rarement, en bas de page. Un geste que le serveur refuserait n'est pas proposé. */
@Composable
fun MealOptions(meal: Meal, viewModel: MealViewModel, onOpenPlace: (String) -> Unit, onCorrect: () -> Unit) {
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        QuietButton(R.string.outing_open_place, icon = R.drawable.ic_pin) { onOpenPlace(meal.placeId) }
        if (meal.self != null) QuietButton(R.string.facts_open, icon = R.drawable.ic_edit, onClick = onCorrect)
        if (meal.canLeave) QuietButton(R.string.presence_leave) { viewModel.setPresence(isPresent = false) }
        if (meal.canDelete) QuietButton(R.string.meal_delete) { isDeleting = true }
    }
    if (isDeleting) DeleteDialog(onDismiss = { isDeleting = false }, onDelete = viewModel::delete)
}

@Composable
private fun QuietButton(text: Int, @DrawableRes icon: Int? = null, onClick: () -> Unit) =
    BeefButton(stringResource(text), onClick, style = ButtonStyle.QUIET, icon = icon)

@Composable
private fun DeleteDialog(onDismiss: () -> Unit, onDelete: () -> Unit) = ConfirmDialog(
    title = R.string.meal_delete_title,
    reason = R.string.meal_delete_reason,
    keep = DialogChoice(R.string.meal_delete_cancel, onDismiss),
    destroy = DialogChoice(R.string.meal_delete, onDelete)
)

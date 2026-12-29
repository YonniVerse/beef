package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.R
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ConfirmDialog
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.LinkRow
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.feature.crew.ui.SheetTitle
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.canDelete
import mg.beef.app.feature.meal.domain.canFill
import mg.beef.app.feature.meal.domain.canLeave

/** Ce qui se change dans un repas, derrière « Modifier ». Un geste que le serveur refuserait n'est pas proposé. */
@Composable
fun MealOptions(meal: Meal, viewModel: MealViewModel, exits: MealOptionExits, onDismiss: () -> Unit) {
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    val close = { action: () -> Unit ->
        onDismiss()
        action()
    }
    if (isDeleting) return DeleteDialog(onDismiss = { isDeleting = false }, onDelete = { close(viewModel::delete) })
    BottomSheet(onDismiss) {
        SheetTitle(R.string.meal_edit_title)
        Column {
            if (meal.canFill(meal.selfId) && meal.myDishes.isNotEmpty()) {
                Option(R.string.share_edit) { close(exits.onFill) }
            }
            if (meal.self != null) Option(R.string.facts_open) { close(exits.onCorrect) }
            Option(R.string.outing_open_place) { close(exits.onOpenPlace) }
            if (meal.canLeave) Option(R.string.presence_leave) { close { viewModel.setPresence(isPresent = false) } }
            if (meal.canDelete) {
                LinkRow(stringResource(R.string.meal_delete), {
                    isDeleting = true
                }, color = ColorPair.DESTROY.foreground)
            }
        }
    }
}

@Composable
private fun Option(text: Int, onClick: () -> Unit) {
    LinkRow(stringResource(text), onClick)
    RowDivider()
}

@Composable
private fun DeleteDialog(onDismiss: () -> Unit, onDelete: () -> Unit) = ConfirmDialog(
    title = R.string.meal_delete_title,
    reason = R.string.meal_delete_reason,
    keep = DialogChoice(R.string.meal_delete_cancel, onDismiss),
    destroy = DialogChoice(R.string.meal_delete, onDelete)
)

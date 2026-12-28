package mg.beef.app.feature.place.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.domain.Refusal
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair

/** Une saisie a disparu : la personne doit savoir pourquoi, même si l'envoi a eu lieu sans elle. */
@Composable
fun RefusalDialog(refusal: Refusal, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { BeefButton(stringResource(R.string.refusal_dismiss), onDismiss) },
        title = { Text(stringResource(refusal.title, refusal.label), style = BeefText.sheetTitle) },
        text = { Text(stringResource(refusal.reason)) },
        containerColor = ColorPair.BODY.background,
        titleContentColor = ColorPair.BODY.foreground,
        textContentColor = ColorPair.BODY.foreground
    )
}

private val Refusal.title: Int
    get() = when (kind) {
        EntryKind.ADD_PLACE, EntryKind.ADD_DISH -> R.string.refusal_title
        EntryKind.CORRECT_DISH -> R.string.refusal_correction_title
        EntryKind.RECORD_MEAL -> R.string.refusal_meal_title
        EntryKind.ADD_PHOTO -> R.string.refusal_photo_title
        EntryKind.RATE_MEAL -> R.string.refusal_rating_title
    }

private val Refusal.reason: Int
    get() = when (kind) {
        EntryKind.ADD_PLACE -> if (isDuplicate) R.string.refusal_duplicate else R.string.refusal_other
        EntryKind.ADD_DISH -> R.string.refusal_dish
        EntryKind.CORRECT_DISH -> if (isDuplicate) R.string.refusal_correction_duplicate else R.string.refusal_dish
        EntryKind.RECORD_MEAL -> R.string.refusal_meal
        EntryKind.ADD_PHOTO -> R.string.refusal_photo
        EntryKind.RATE_MEAL -> R.string.refusal_rating
    }

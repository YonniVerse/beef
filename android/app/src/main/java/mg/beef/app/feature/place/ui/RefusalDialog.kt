package mg.beef.app.feature.place.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.place.domain.PlaceRefusal

/** Le lieu a disparu de la carte : la personne doit savoir pourquoi, même si l'envoi a eu lieu sans elle. */
@Composable
fun RefusalDialog(refusal: PlaceRefusal, onDismiss: () -> Unit) {
    val reason = if (refusal.isDuplicate) R.string.refusal_duplicate else R.string.refusal_other
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { BeefButton(stringResource(R.string.refusal_dismiss), onDismiss) },
        title = { Text(stringResource(R.string.refusal_title, refusal.placeName), style = BeefText.sheetTitle) },
        text = { Text(stringResource(reason)) },
        containerColor = ColorPair.BODY.background,
        titleContentColor = ColorPair.BODY.foreground,
        textContentColor = ColorPair.BODY.foreground
    )
}

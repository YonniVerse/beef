package mg.beef.app.core.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import mg.beef.app.R

/** Dit une chose qui n'attend pas de choix. */
@Composable
fun NoticeDialog(title: String, reason: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { BeefButton(stringResource(R.string.refusal_dismiss), onDismiss) },
        title = { Text(title, style = BeefText.sheetTitle) },
        text = { Text(reason, style = BeefText.body) },
        containerColor = ColorPair.BODY.background,
        titleContentColor = ColorPair.BODY.foreground,
        textContentColor = ColorPair.BODY.foreground
    )
}

package mg.beef.app.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R

/** Dit une chose. [action], s'il y en a une, est ce qu'on propose de faire : elle passe devant. */
@Composable
fun NoticeDialog(
    title: String,
    reason: String,
    onDismiss: () -> Unit,
    @StringRes dismissText: Int = R.string.refusal_dismiss,
    action: DialogChoice? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                action?.let { BeefButton(stringResource(it.label), it.onChoose) }
                val style = if (action == null) ButtonStyle.MAIN else ButtonStyle.QUIET
                BeefButton(stringResource(dismissText), onDismiss, style = style)
            }
        },
        title = { Text(title, style = BeefText.sheetTitle) },
        text = { Text(reason, style = BeefText.body) },
        containerColor = ColorPair.BODY.background,
        titleContentColor = ColorPair.BODY.foreground,
        textContentColor = ColorPair.BODY.foreground
    )
}

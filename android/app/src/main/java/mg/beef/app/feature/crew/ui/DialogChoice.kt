package mg.beef.app.feature.crew.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState

/** Un choix : [main] est mis en avant, [other] est l'autre bouton. */
class DialogChoice(val label: Int, val onChoose: () -> Unit)

@Composable
fun ConfirmDialog(title: Int, reason: Int, main: DialogChoice, other: DialogChoice, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BeefButton(stringResource(main.label), main.onChoose)
                BeefButton(stringResource(other.label), other.onChoose, style = ButtonStyle.QUIET)
            }
        },
        title = { Text(stringResource(title), style = BeefText.sheetTitle) },
        text = { Text(stringResource(reason), style = BeefText.body) },
        containerColor = ColorPair.BODY.background,
        titleContentColor = ColorPair.BODY.foreground,
        textContentColor = ColorPair.BODY.foreground
    )
}

/** Une note ou un repas commencé n'existe que sur ce téléphone : le garder est le choix mis en avant. */
@Composable
fun UnfinishedEntryDialog(uiState: SessionUiState, action: SessionAction, onContinue: () -> Unit, onKeep: () -> Unit) {
    if (uiState.errorOf(action) != SessionError.UNFINISHED_ENTRY) return
    val anyway = when (action) {
        SessionAction.SIGN_IN -> R.string.rating_lose_sign_in
        SessionAction.SIGN_OUT -> R.string.rating_lose_sign_out
        SessionAction.DELETE_ACCOUNT -> R.string.rating_lose_delete
        else -> R.string.rating_lose_leave
    }
    val isOtherAccount = action == SessionAction.SIGN_IN
    ConfirmDialog(
        title = R.string.rating_unfinished_title,
        reason = if (isOtherAccount) R.string.rating_of_other_account else R.string.error_unfinished_rating,
        main = DialogChoice(R.string.rating_keep, onKeep),
        other = DialogChoice(anyway, onContinue),
        onDismiss = onKeep
    )
}

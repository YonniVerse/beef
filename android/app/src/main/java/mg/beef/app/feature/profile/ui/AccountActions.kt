package mg.beef.app.feature.profile.ui

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ConfirmDialog
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.crew.ui.ActionError
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.UnfinishedEntryDialog
import mg.beef.app.feature.profile.domain.PersonName
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState

@Composable
fun RenameSheet(name: String, onDismiss: () -> Unit, onRename: (PersonName) -> Unit) = BottomSheet(onDismiss) {
    val typed = rememberTextFieldState(name)
    var isRefused by rememberSaveable { mutableStateOf(false) }
    val submit = {
        val parsed = PersonName.parse(typed.text.toString())
        isRefused = parsed == null
        if (parsed != null) onRename(parsed)
    }
    Text(stringResource(R.string.profile_rename), Modifier.semantics { heading() }, style = BeefText.sheetTitle)
    BeefField(
        state = typed,
        label = stringResource(R.string.profile_name),
        maxLength = PersonName.MAX_LENGTH,
        onSubmit = submit,
        errorMessage = if (isRefused) stringResource(R.string.error_invalid_person_name) else null,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done)
    )
    BeefButton(stringResource(R.string.profile_rename_save), submit)
}

/** Sans retour possible : on demande avant, et une saisie qui attend retient la suppression. */
@Composable
fun DeleteAccountAction(session: SessionUiState, actions: CrewActions) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    val isRunning = session.isRunning(SessionAction.DELETE_ACCOUNT)
    TextLink(
        text = stringResource(if (isRunning) R.string.profile_delete_running else R.string.profile_delete),
        onClick = { isAsking = true },
        isEnabled = !session.isBusy,
        color = ColorPair.DESTROY.foreground
    )
    ActionError(session, SessionAction.DELETE_ACCOUNT)
    UnfinishedEntryDialog(
        uiState = session,
        action = SessionAction.DELETE_ACCOUNT,
        onContinue = { actions.onDeleteAccount(true) },
        onKeep = actions.onDismissError
    )
    if (!isAsking) return
    val confirm = {
        isAsking = false
        actions.onDeleteAccount(false)
    }
    ConfirmDialog(
        title = R.string.profile_delete_title,
        reason = R.string.profile_delete_reason,
        keep = DialogChoice(R.string.profile_delete_cancel) { isAsking = false },
        destroy = DialogChoice(R.string.profile_delete, confirm)
    )
}

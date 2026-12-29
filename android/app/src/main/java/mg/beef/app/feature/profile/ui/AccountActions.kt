package mg.beef.app.feature.profile.ui

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ConfirmDialog
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.LinkRow
import mg.beef.app.feature.crew.ui.ActionError
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.SheetTitle
import mg.beef.app.feature.crew.ui.UnfinishedEntryDialog
import mg.beef.app.feature.profile.domain.PersonName
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState

@Composable
fun ProfileEditSheet(name: String, onDismiss: () -> Unit, onPhoto: () -> Unit, onRename: (PersonName) -> Unit) =
    BottomSheet(onDismiss) {
        val typed = rememberTextFieldState(name)
        var isRefused by rememberSaveable { mutableStateOf(false) }
        val submit = {
            val parsed = PersonName.parse(typed.text.toString())
            isRefused = parsed == null
            if (parsed != null) onRename(parsed)
        }
        SheetTitle(R.string.profile_edit_title)
        BeefField(
            state = typed,
            label = stringResource(R.string.profile_name),
            maxLength = PersonName.MAX_LENGTH,
            onSubmit = submit,
            errorMessage = if (isRefused) stringResource(R.string.error_invalid_person_name) else null,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done)
        )
        BeefButton(stringResource(R.string.profile_rename_save), submit)
        BeefButton(stringResource(R.string.profile_photo_change), onPhoto, style = ButtonStyle.QUIET)
    }

/** Pour qui change de compte. Une saisie qui attend retient le départ. */
@Composable
fun SignOutRow(session: SessionUiState, actions: CrewActions) {
    val isRunning = session.isRunning(SessionAction.SIGN_OUT)
    LinkRow(
        title = stringResource(if (isRunning) R.string.sign_out_running else R.string.profile_sign_out),
        onOpen = { actions.onSignOut(false) },
        isEnabled = !session.isBusy
    )
    ActionError(session, SessionAction.SIGN_OUT)
    UnfinishedEntryDialog(session, SessionAction.SIGN_OUT, { actions.onSignOut(true) }, actions.onDismissError)
}

/** Sans retour possible : on demande avant, et une saisie qui attend retient la suppression. */
@Composable
fun DeleteAccountAction(session: SessionUiState, actions: CrewActions) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    val isRunning = session.isRunning(SessionAction.DELETE_ACCOUNT)
    LinkRow(
        title = stringResource(if (isRunning) R.string.profile_delete_running else R.string.profile_delete),
        onOpen = { isAsking = true },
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

package mg.beef.app.feature.crew.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.ButtonState
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ConfirmDialog
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState

@Composable
fun CrewCreatedDate(createdAt: String) {
    val date = runCatching { OffsetDateTime.parse(createdAt).toLocalDate() }.getOrNull() ?: return
    val formatted = date.format(DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.FRENCH))
    Text(
        stringResource(R.string.crew_created_date, formatted),
        modifier = Modifier.padding(bottom = 16.dp),
        color = ColorPair.SECONDARY.foreground,
        style = BeefText.small
    )
}

@Composable
fun CrewRenameSheet(name: String, uiState: SessionUiState, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    val typed = rememberTextFieldState(name)
    var isRefused by rememberSaveable { mutableStateOf(false) }
    var hasSubmitted by rememberSaveable { mutableStateOf(false) }
    val isRunning = uiState.isRunning(SessionAction.RENAME_CREW)
    LaunchedEffect(hasSubmitted, uiState.status) {
        if (hasSubmitted && !uiState.isBusy && uiState.errorOf(SessionAction.RENAME_CREW) == null) onDismiss()
    }
    val submit = {
        val parsed = CrewName.parse(typed.text.toString())
        isRefused = parsed == null
        if (parsed != null) {
            hasSubmitted = true
            onRename(parsed.value)
        }
    }
    BottomSheet(onDismiss) {
        Text(stringResource(R.string.crew_rename), Modifier.semantics { heading() }, style = BeefText.sheetTitle)
        BeefField(
            state = typed,
            label = stringResource(R.string.crew_rename_name),
            maxLength = CrewName.MAX_LENGTH,
            onSubmit = submit,
            errorMessage = if (isRefused) stringResource(R.string.error_invalid_crew_name) else null
        )
        ActionError(uiState, SessionAction.RENAME_CREW)
        BeefButton(
            text = stringResource(if (isRunning) R.string.crew_rename_running else R.string.profile_rename_save),
            onClick = submit,
            isEnabled = !uiState.isBusy,
            state = if (isRunning) ButtonState.WAITING else ButtonState.READY
        )
    }
}

/** Le retrait se confirme avec le nom : se tromper de personne lui ferait perdre l'accès aux repas. */
@Composable
fun RemoveMemberDialog(name: String, onDismiss: () -> Unit, onConfirm: () -> Unit) = ConfirmDialog(
    title = R.string.crew_remove_member_title,
    reason = R.string.crew_remove_member_reason,
    keep = DialogChoice(R.string.crew_remove_member_cancel, onDismiss),
    destroy = DialogChoice(R.string.crew_remove_member, onConfirm),
    name = name
)

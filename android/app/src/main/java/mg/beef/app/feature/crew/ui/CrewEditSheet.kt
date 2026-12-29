package mg.beef.app.feature.crew.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.ButtonState
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ConfirmDialog
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.ui.MemberFaces
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState

/** Tout ce qui gère la bande : son nom, qui en fait partie, et mon départ. */
@Composable
fun CrewEditSheet(crew: Crew, uiState: SessionUiState, actions: CrewActions, onDismiss: () -> Unit) {
    var removedId by rememberSaveable { mutableStateOf<String?>(null) }
    BottomSheet(onDismiss) {
        SheetTitle(R.string.crew_edit_title)
        CrewNameForm(crew.name, uiState, actions.onRename, onDismiss)
        val others = crew.members.filter { it.id != crew.selfId }
        if (crew.isCreator && others.isNotEmpty()) {
            RemovableMembers(others, crew, isEnabled = !uiState.isBusy, onRemove = { removedId = it })
            ActionError(uiState, SessionAction.REMOVE_MEMBER)
        }
        LeaveAction(uiState, actions)
    }
    crew.members.find { it.id == removedId }?.let { member ->
        RemoveMemberDialog(member.name, onDismiss = { removedId = null }) {
            removedId = null
            actions.onRemoveMember(member.id)
        }
    }
}

@Composable
fun SheetTitle(@StringRes title: Int) =
    Text(stringResource(title), Modifier.semantics { heading() }, style = BeefText.sheetTitle)

@Composable
private fun CrewNameForm(name: String, uiState: SessionUiState, onRename: (String) -> Unit, onDone: () -> Unit) {
    val typed = rememberTextFieldState(name)
    var isRefused by rememberSaveable { mutableStateOf(false) }
    var hasSubmitted by rememberSaveable { mutableStateOf(false) }
    val isRunning = uiState.isRunning(SessionAction.RENAME_CREW)
    LaunchedEffect(hasSubmitted, uiState.status) {
        if (hasSubmitted && !uiState.isBusy && uiState.errorOf(SessionAction.RENAME_CREW) == null) onDone()
    }
    val submit = {
        val parsed = CrewName.parse(typed.text.toString())
        isRefused = parsed == null
        if (parsed != null) {
            hasSubmitted = true
            onRename(parsed.value)
        }
    }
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

@Composable
private fun RemovableMembers(members: List<CrewMember>, crew: Crew, isEnabled: Boolean, onRemove: (String) -> Unit) {
    Column(Modifier.padding(top = 10.dp)) {
        members.forEachIndexed { index, member ->
            if (index > 0) RowDivider()
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                MemberFaces(listOf(member), crew, size = 44.dp)
                Text(member.name, Modifier.weight(1f), style = BeefText.label)
                val spoken = stringResource(R.string.crew_remove_member, member.name)
                TextLink(
                    text = stringResource(R.string.crew_remove_member_short),
                    onClick = { onRemove(member.id) },
                    modifier = Modifier.semantics { contentDescription = spoken },
                    isEnabled = isEnabled,
                    color = ColorPair.DESTROY.foreground
                )
            }
        }
    }
}

/** Le retrait se confirme avec le nom : se tromper de personne lui ferait perdre l'accès aux repas. */
@Composable
private fun RemoveMemberDialog(name: String, onDismiss: () -> Unit, onConfirm: () -> Unit) = ConfirmDialog(
    title = R.string.crew_remove_member_title,
    reason = R.string.crew_remove_member_reason,
    keep = DialogChoice(R.string.crew_remove_member_cancel, onDismiss),
    destroy = DialogChoice(R.string.crew_remove_member, onConfirm),
    name = name
)

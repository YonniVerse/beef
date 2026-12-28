package mg.beef.app.feature.crew.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.ui.MemberFaces
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState
import mg.beef.app.feature.session.ui.message

/** La bande : qui en est, comment y faire entrer quelqu'un, comment en sortir. */
@Composable
fun CrewPage(crew: Crew, uiState: SessionUiState, actions: CrewActions, onClose: () -> Unit) {
    PageFrame(crew.name, onClose) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            crew.members.forEach { member ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    MemberFaces(listOf(member), crew, size = 44.dp)
                    val isSelf = member.id == crew.selfId
                    val name = if (isSelf) stringResource(R.string.member_self, member.name) else member.name
                    Text(name, style = BeefText.action)
                }
            }
            Text(stringResource(R.string.crew_invite_title), Modifier.padding(top = 12.dp), style = BeefText.cardTitle)
            CodeLabel(crew.inviteCode)
            InviteActions(crew)
            Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LeaveAction(uiState, actions)
                SignOutAction(uiState, actions)
            }
        }
    }
}

/** Le départ se confirme : les repas et les photos de la bande ne seront plus visibles. */
@Composable
fun LeaveAction(uiState: SessionUiState, actions: CrewActions) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    val isRunning = uiState.isRunning(SessionAction.LEAVE_CREW)
    BeefButton(
        text = stringResource(if (isRunning) R.string.crew_leave_running else R.string.crew_leave_action),
        onClick = { isAsking = true },
        isEnabled = !uiState.isBusy,
        style = ButtonStyle.QUIET
    )
    ActionError(uiState, SessionAction.LEAVE_CREW)
    UnfinishedRatingDialog(uiState, SessionAction.LEAVE_CREW, { actions.onLeave(true) }, actions.onKeepRating)
    if (!isAsking) return
    val confirm = {
        isAsking = false
        actions.onLeave(false)
    }
    ConfirmDialog(
        title = R.string.crew_leave_title,
        reason = R.string.crew_leave_reason,
        main = DialogChoice(R.string.crew_leave_action, confirm),
        other = DialogChoice(R.string.crew_leave_cancel) { isAsking = false },
        onDismiss = { isAsking = false }
    )
}

/** La note incomplète a sa propre question : elle ne s'écrit pas aussi en erreur. */
@Composable
fun ActionError(uiState: SessionUiState, action: SessionAction) {
    val error = uiState.errorOf(action)?.takeIf { it != SessionError.UNFINISHED_RATING } ?: return
    ErrorMessage(stringResource(error.message))
}

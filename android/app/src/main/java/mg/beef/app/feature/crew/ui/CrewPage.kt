package mg.beef.app.feature.crew.ui

import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ConfirmDialog
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.choose.ui.QuietAction
import mg.beef.app.feature.goal.ui.GoalActions
import mg.beef.app.feature.goal.ui.GoalSection
import mg.beef.app.feature.goal.ui.GoalsUiState
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.ui.ProfilePhotoViewer
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState
import mg.beef.app.feature.session.ui.message

private val CreatedDate = DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.FRENCH)

/** La bande : qui en est, ce qu'elle veut atteindre, ce qu'elle a vécu. Ce qui la gère attend derrière « Modifier ». */
@Composable
fun CrewPage(
    crew: Crew,
    uiState: SessionUiState,
    actions: CrewActions,
    goals: GoalsUiState,
    places: List<Place>,
    goalActions: GoalActions,
    exits: CrewExits,
    onClose: () -> Unit
) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    var isInviting by rememberSaveable { mutableStateOf(false) }
    var viewedMemberId by rememberSaveable { mutableStateOf<String?>(null) }
    val openEdit = {
        // L'erreur d'un essai précédent ne concerne plus ce qu'on va faire.
        if (uiState.status != null && !uiState.isBusy) actions.onDismissError()
        isEditing = true
    }
    PageFrame(
        title = null,
        onClose = onClose,
        trailing = { QuietAction(stringResource(R.string.crew_edit), openEdit) }
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp, 4.dp, 20.dp, 20.dp)) {
            CrewHeading(crew)
            CrewFaces(crew, exits.onOpenProfile, { viewedMemberId = it }, onInvite = { isInviting = true })
            GoalSection(goals, crew, places, goalActions)
            CrewMemories(goals, exits.onOpenAlbum)
        }
    }
    if (isEditing) CrewEditSheet(crew, uiState, actions, onDismiss = { isEditing = false })
    if (isInviting) InviteSheet(crew, onDismiss = { isInviting = false })
    crew.members.find { it.id == viewedMemberId }?.let { member ->
        ProfilePhotoViewer(member, crew, onClose = { viewedMemberId = null })
    }
}

@Composable
private fun CrewHeading(crew: Crew) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = crew.name,
            modifier = Modifier.semantics { heading() },
            style = BeefText.placeTitle,
            textAlign = TextAlign.Center
        )
        val date = runCatching { OffsetDateTime.parse(crew.createdAt).toLocalDate() }.getOrNull() ?: return@Column
        Text(
            text = stringResource(R.string.crew_created_date, date.format(CreatedDate)),
            modifier = Modifier.padding(top = 6.dp),
            color = ColorPair.SECONDARY.foreground,
            textAlign = TextAlign.Center
        )
    }
}

/** Le départ se confirme : les repas et les photos de la bande ne seront plus visibles. */
@Composable
fun LeaveAction(uiState: SessionUiState, actions: CrewActions) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    val isRunning = uiState.isRunning(SessionAction.LEAVE_CREW)
    val text = stringResource(if (isRunning) R.string.crew_leave_running else R.string.crew_leave_action)
    TextLink(text, { isAsking = true }, isEnabled = !uiState.isBusy, color = ColorPair.SECONDARY.foreground)
    ActionError(uiState, SessionAction.LEAVE_CREW)
    UnfinishedEntryDialog(uiState, SessionAction.LEAVE_CREW, { actions.onLeave(true) }, actions.onDismissError)
    if (!isAsking) return
    val confirm = {
        isAsking = false
        actions.onLeave(false)
    }
    ConfirmDialog(
        title = R.string.crew_leave_title,
        reason = R.string.crew_leave_reason,
        keep = DialogChoice(R.string.crew_leave_cancel) { isAsking = false },
        destroy = DialogChoice(R.string.crew_leave_action, confirm)
    )
}

/** La note incomplète a sa propre question : elle ne s'écrit pas aussi en erreur. */
@Composable
fun ActionError(uiState: SessionUiState, action: SessionAction) {
    val error = uiState.errorOf(action)?.takeIf { it != SessionError.UNFINISHED_ENTRY } ?: return
    ErrorMessage(stringResource(error.message))
}

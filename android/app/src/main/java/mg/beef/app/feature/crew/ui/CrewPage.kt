package mg.beef.app.feature.crew.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ConfirmDialog
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.FigureGrid
import mg.beef.app.core.ui.FigureSpec
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.TextLink
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.goal.ui.GoalActions
import mg.beef.app.feature.goal.ui.GoalSection
import mg.beef.app.feature.goal.ui.GoalsUiState
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.profile.domain.CrewFigures
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.ui.MemberFaces
import mg.beef.app.feature.session.ui.ProfilePhotoViewer
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState
import mg.beef.app.feature.session.ui.message

private val MEMBERS_TOP_PADDING = 8.dp
private val HEADER_ICON_SIZE = 20.dp
private val MIN_TOUCH_SIZE = 48.dp

/** La bande : qui en est, ce qu'elle veut atteindre, ce qu'elle a fait, comment en sortir. */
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
    var isRenaming by rememberSaveable { mutableStateOf(false) }
    var memberToRemove by rememberSaveable { mutableStateOf<String?>(null) }
    var viewedMemberId by rememberSaveable { mutableStateOf<String?>(null) }
    val openRename = {
        // L'erreur d'un essai précédent ne concerne plus ce qu'on va écrire.
        if (uiState.errorOf(SessionAction.RENAME_CREW) != null) actions.onDismissError()
        isRenaming = true
    }
    // Hors du défilement : le départ se voit sans chercher, et la raison d'un refus n'est jamais coupée.
    PageFrame(
        title = crew.name,
        onClose = onClose,
        titleAction = { HeaderEditButton(openRename) },
        trailing = {
            RoundButton(R.drawable.ic_settings, stringResource(R.string.crew_settings), exits.onOpenSettings)
        },
        action = { LeaveAction(uiState, actions) }
    ) {
        CrewPageContent(crew, uiState, goals, places, goalActions, exits, { viewedMemberId = it }) {
            memberToRemove = it
        }
    }
    CrewPageOverlays(
        crew = crew,
        uiState = uiState,
        isRenaming = isRenaming,
        viewedMemberId = viewedMemberId,
        memberToRemove = memberToRemove,
        actions = actions,
        onCloseRename = { isRenaming = false },
        onClosePhoto = { viewedMemberId = null },
        onCloseRemove = { memberToRemove = null }
    )
}

@Composable
private fun CrewPageOverlays(
    crew: Crew,
    uiState: SessionUiState,
    isRenaming: Boolean,
    viewedMemberId: String?,
    memberToRemove: String?,
    actions: CrewActions,
    onCloseRename: () -> Unit,
    onClosePhoto: () -> Unit,
    onCloseRemove: () -> Unit
) {
    if (isRenaming) CrewRenameSheet(crew.name, uiState, onCloseRename, actions.onRename)
    crew.members.find { it.id == viewedMemberId }?.let { member ->
        ProfilePhotoViewer(member, crew, onClose = onClosePhoto)
    }
    crew.members.find { it.id == memberToRemove }?.let { member ->
        RemoveMemberDialog(member.name, onDismiss = onCloseRemove) {
            onCloseRemove()
            actions.onRemoveMember(member.id)
        }
    }
}

@Composable
private fun HeaderEditButton(onRename: () -> Unit) {
    val label = stringResource(R.string.crew_rename)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(MIN_TOUCH_SIZE)
            .clip(CircleShape)
            .pressable(onRename)
            .semantics { contentDescription = label }
    ) {
        Icon(
            painterResource(R.drawable.ic_edit),
            contentDescription = null,
            tint = ColorPair.SECONDARY.foreground,
            modifier = Modifier.size(HEADER_ICON_SIZE)
        )
    }
}

@Composable
private fun CrewPageContent(
    crew: Crew,
    uiState: SessionUiState,
    goals: GoalsUiState,
    places: List<Place>,
    goalActions: GoalActions,
    exits: CrewExits,
    onViewPhoto: (String) -> Unit,
    onRemoveMember: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp, 4.dp, 20.dp, 20.dp)) {
        CrewCreatedDate(crew.createdAt)
        Section(stringResource(R.string.crew_members), topPadding = MEMBERS_TOP_PADDING) {
            crew.members.forEach { member ->
                MemberRow(
                    member = member,
                    crew = crew,
                    onOpenProfile = exits.onOpenProfile,
                    onViewPhoto = { onViewPhoto(member.id) },
                    canRemove = !uiState.isBusy,
                    onRemove = { onRemoveMember(member.id) }
                )
                RowDivider()
            }
            ActionError(uiState, SessionAction.REMOVE_MEMBER)
            InviteRow(crew)
        }
        GoalSection(goals, places, goalActions, canAdd = crew.isReady)
        goals.figures?.let { CrewFigureRows(it) }
    }
}

/** Ma ligne ouvre mon profil. La photo d'un membre s'ouvre en grand. Le créateur peut retirer un autre membre. */
@Composable
private fun MemberRow(
    member: CrewMember,
    crew: Crew,
    onOpenProfile: () -> Unit,
    onViewPhoto: () -> Unit,
    canRemove: Boolean,
    onRemove: () -> Unit
) {
    val isSelf = member.id == crew.selfId
    val canRemoveThis = !isSelf && crew.isCreator
    val name = if (isSelf) stringResource(R.string.member_self, member.name) else member.name
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isSelf) Modifier.clickable(onClick = onOpenProfile) else Modifier)
            .padding(vertical = 8.dp)
    ) {
        MemberAvatar(member, crew, onViewPhoto)
        Column(Modifier.weight(1f)) {
            Text(name, style = BeefText.label)
            if (isSelf) Text(stringResource(R.string.crew_open_profile), color = ColorPair.SECONDARY.foreground)
            if (canRemoveThis && isLargeText()) RemoveMemberLink(member.name, canRemove, onRemove)
        }
        if (canRemoveThis && !isLargeText()) RemoveMemberLink(member.name, canRemove, onRemove)
    }
}

@Composable
private fun MemberAvatar(member: CrewMember, crew: Crew, onViewPhoto: () -> Unit) {
    val viewPhotoLabel = stringResource(R.string.profile_photo_open, member.name)
    val clickable = if (member.photo != null) {
        Modifier.clickable(onClickLabel = viewPhotoLabel, role = Role.Button, onClick = onViewPhoto)
    } else {
        Modifier
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .sizeIn(minWidth = MIN_TOUCH_SIZE, minHeight = MIN_TOUCH_SIZE)
            .clip(CircleShape)
            .then(clickable)
    ) {
        MemberFaces(listOf(member), crew, size = 46.dp)
    }
}

@Composable
private fun RemoveMemberLink(name: String, isEnabled: Boolean, onRemove: () -> Unit) {
    val spoken = stringResource(R.string.crew_remove_member, name)
    TextLink(
        text = stringResource(R.string.crew_remove_member_short),
        onClick = onRemove,
        modifier = Modifier.semantics { contentDescription = spoken },
        isEnabled = isEnabled,
        color = ColorPair.DESTROY.foreground
    )
}

@Composable
private fun InviteRow(crew: Crew) {
    // Épelé signe par signe, sinon TalkBack essaie de le prononcer comme un mot.
    val spelled = stringResource(R.string.invite_code_description, crew.inviteCode.value.toList().joinToString(", "))
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.crew_invite_title), style = BeefText.label)
            Text(
                text = stringResource(R.string.crew_invite_code, crew.inviteCode.displayed),
                color = ColorPair.SECONDARY.foreground,
                modifier = Modifier.semantics { contentDescription = spelled }
            )
        }
        BeefButton(
            text = stringResource(R.string.crew_invite_share),
            onClick = rememberInvitation(crew),
            modifier = Modifier.width(IntrinsicSize.Max),
            style = ButtonStyle.QUIET,
            icon = R.drawable.ic_share
        )
    }
}

@Composable
private fun CrewFigureRows(figures: CrewFigures) = Section(stringResource(R.string.crew_figures)) {
    FigureGrid(
        listOf(
            FigureSpec(figures.mealCount, R.plurals.crew_meals, R.drawable.ic_utensils),
            FigureSpec(figures.dishCount, R.plurals.profile_dishes, R.drawable.ic_dish),
            FigureSpec(figures.placeCount, R.plurals.crew_places, R.drawable.ic_pin),
            FigureSpec(figures.photoCount, R.plurals.crew_photos, R.drawable.ic_image)
        )
    )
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

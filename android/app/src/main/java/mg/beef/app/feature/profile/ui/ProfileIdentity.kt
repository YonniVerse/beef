package mg.beef.app.feature.profile.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.TextLink
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.feature.meal.ui.PhotoImportViewModel
import mg.beef.app.feature.meal.ui.PhotoProblem
import mg.beef.app.feature.meal.ui.PhotoSources
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.MemberFaces
import mg.beef.app.feature.session.ui.ProfilePhotoViewer

/** Ma photo et mon nom, tels que ma bande les voit. */
@Composable
fun ProfileIdentity(crew: Crew, actions: IdentityActions, imports: PhotoImportViewModel) {
    val self = crew.self ?: return
    var isRenaming by rememberSaveable { mutableStateOf(false) }
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    var isViewingPhoto by rememberSaveable { mutableStateOf(false) }
    val hasPhoto = self.photo != null
    val avatarLabel = if (hasPhoto) {
        stringResource(R.string.profile_photo_open, self.name)
    } else {
        stringResource(R.string.profile_photo_change)
    }
    IdentityRow(self, crew, avatarLabel) { if (hasPhoto) isViewingPhoto = true else isChoosing = true }
    IdentityButtons(onPhoto = { isChoosing = true }, onRename = { isRenaming = true })
    IdentityOverlays(
        self = self,
        crew = crew,
        isViewingPhoto = isViewingPhoto,
        isChoosing = isChoosing,
        isRenaming = isRenaming,
        actions = actions,
        imports = imports,
        onCloseViewer = { isViewingPhoto = false },
        onSwitchToPicker = {
            isViewingPhoto = false
            isChoosing = true
        },
        onClosePicker = { isChoosing = false },
        onCloseRename = { isRenaming = false }
    )
}

@Composable
private fun IdentityRow(self: CrewMember, crew: Crew, avatarLabel: String, onAvatarClick: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        MemberFaces(
            members = listOf(self),
            crew = crew,
            size = 76.dp,
            modifier = Modifier.clip(CircleShape).clickable(onClickLabel = avatarLabel, role = Role.Button) {
                onAvatarClick()
            }
        )
        Column(Modifier.weight(1f)) {
            Text(self.name, style = BeefText.screenTitle)
            if (self.isPhotoWaiting) {
                Text(
                    text = stringResource(R.string.profile_photo_waiting),
                    color = ColorPair.SECONDARY.foreground,
                    style = BeefText.small
                )
            }
        }
    }
}

@Composable
private fun IdentityOverlays(
    self: CrewMember,
    crew: Crew,
    isViewingPhoto: Boolean,
    isChoosing: Boolean,
    isRenaming: Boolean,
    actions: IdentityActions,
    imports: PhotoImportViewModel,
    onCloseViewer: () -> Unit,
    onSwitchToPicker: () -> Unit,
    onClosePicker: () -> Unit,
    onCloseRename: () -> Unit
) {
    if (isViewingPhoto) ProfilePhotoViewer(self, crew, onCloseViewer, onSwitchToPicker)
    if (isChoosing) PhotoSheet(self, actions.onRemovePhoto, imports, onDismiss = onClosePicker)
    if (!isRenaming) return
    RenameSheet(self.name, onDismiss = onCloseRename) { name ->
        onCloseRename()
        actions.onRename(name)
    }
}

@Composable
private fun IdentityButtons(onPhoto: () -> Unit, onRename: () -> Unit) {
    if (isLargeText()) {
        Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BeefButton(stringResource(R.string.profile_photo_change), onPhoto, style = ButtonStyle.QUIET)
            BeefButton(stringResource(R.string.profile_rename), onRename, style = ButtonStyle.QUIET)
        }
    } else {
        Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BeefButton(
                stringResource(R.string.profile_photo_change),
                onPhoto,
                Modifier.weight(1f),
                style = ButtonStyle.QUIET
            )
            BeefButton(
                stringResource(R.string.profile_rename),
                onRename,
                Modifier.weight(1f),
                style = ButtonStyle.QUIET
            )
        }
    }
}

@Composable
private fun PhotoSheet(self: CrewMember, onRemove: () -> Unit, imports: PhotoImportViewModel, onDismiss: () -> Unit) {
    val uiState by imports.uiState.collectAsStateWithLifecycle()
    BottomSheet(onDismiss) {
        Text(
            text = stringResource(R.string.profile_photo_title),
            modifier = Modifier.semantics { heading() },
            style = BeefText.sheetTitle
        )
        Text(stringResource(R.string.profile_photo_reason), color = ColorPair.SECONDARY.foreground)
        PhotoSources(imports, uiState.importingSource, isSingle = true)
        PhotoProblem(uiState.problem)
        if (self.photo == null) return@BottomSheet
        TextLink(stringResource(R.string.profile_photo_remove), onClick = {
            onDismiss()
            onRemove()
        })
    }
}

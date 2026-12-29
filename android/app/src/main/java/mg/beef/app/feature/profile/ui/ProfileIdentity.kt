package mg.beef.app.feature.profile.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.TextLink
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.choose.ui.QuietAction
import mg.beef.app.feature.meal.ui.PhotoImportViewModel
import mg.beef.app.feature.meal.ui.PhotoProblem
import mg.beef.app.feature.meal.ui.PhotoSources
import mg.beef.app.feature.place.ui.namesTogether
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.MemberFaces
import mg.beef.app.feature.session.ui.ProfilePhotoViewer

private const val MAX_NAMED_FRIENDS = 3
private val FaceSize = 128.dp

/** Ma photo et mon nom, tels que ma bande les voit. */
@Composable
fun ProfileIdentity(crew: Crew, actions: IdentityActions, imports: PhotoImportViewModel) {
    val self = crew.self ?: return
    var isEditing by rememberSaveable { mutableStateOf(false) }
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    var isViewingPhoto by rememberSaveable { mutableStateOf(false) }
    IdentityHeading(
        self = self,
        crew = crew,
        onFace = { if (self.photo == null) isChoosing = true else isViewingPhoto = true },
        onEdit = { isEditing = true }
    )
    val choosePhoto = {
        isViewingPhoto = false
        isEditing = false
        isChoosing = true
    }
    if (isViewingPhoto) ProfilePhotoViewer(self, crew, { isViewingPhoto = false }, choosePhoto)
    if (isChoosing) PhotoSheet(self, actions.onRemovePhoto, imports, onDismiss = { isChoosing = false })
    if (!isEditing) return
    ProfileEditSheet(self.name, onDismiss = { isEditing = false }, onPhoto = choosePhoto) { name ->
        isEditing = false
        actions.onRename(name)
    }
}

@Composable
private fun IdentityHeading(self: CrewMember, crew: Crew, onFace: () -> Unit, onEdit: () -> Unit) {
    val faceLabel = if (self.photo == null) {
        stringResource(R.string.profile_photo_change)
    } else {
        stringResource(R.string.profile_photo_open, self.name)
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.pressable(onFace).semantics { contentDescription = faceLabel }) {
            MemberFaces(listOf(self), crew, Modifier.clearAndSetSemantics { }, size = FaceSize)
        }
        Text(
            text = self.name,
            modifier = Modifier.padding(top = 14.dp).semantics { heading() },
            style = BeefText.placeTitle,
            textAlign = TextAlign.Center
        )
        Text(
            text = if (self.isPhotoWaiting) stringResource(R.string.profile_photo_waiting) else crewSentence(crew),
            modifier = Modifier.padding(top = 6.dp),
            color = ColorPair.SECONDARY.foreground,
            style = BeefText.body.copy(lineBreak = LineBreak.Heading),
            textAlign = TextAlign.Center
        )
        QuietAction(stringResource(R.string.profile_edit), onEdit, Modifier.padding(top = 18.dp))
    }
}

/** « Dans Tacos, avec Toky et Hery » */
@Composable
private fun crewSentence(crew: Crew): String {
    val friends = crew.members.filter { it.id != crew.selfId }.map { it.name }
    return when (friends.size) {
        0 -> stringResource(R.string.profile_in_crew, crew.name)
        1 -> stringResource(R.string.profile_with_friends, crew.name, friends.single())
        in 2..MAX_NAMED_FRIENDS -> stringResource(R.string.profile_with_friends, crew.name, namesTogether(friends))
        else -> stringResource(R.string.profile_with_many_friends, crew.name, friends.size)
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

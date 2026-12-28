package mg.beef.app.feature.meal.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.R
import mg.beef.app.core.data.photo.CaptureFile
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.NoticeDialog
import mg.beef.app.feature.meal.domain.MAX_PHOTOS

/** Ouvre le sélecteur du téléphone, plusieurs photos à la fois. */
@Composable
fun rememberGallery(onChosen: (List<String>) -> Unit): () -> Unit {
    val gallery = rememberLauncherForActivityResult(PickMultipleVisualMedia(MAX_PHOTOS)) { uris ->
        if (uris.isNotEmpty()) onChosen(uris.map { it.toString() })
    }
    return { gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
}

@Composable
private fun rememberCamera(onTaken: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val capture = remember(context) { CaptureFile(context) }
    val camera = rememberLauncherForActivityResult(TakePicture()) { isTaken -> if (isTaken) onTaken() }
    return { camera.launch(capture.address()) }
}

/**
 * Prend une photo avec l'appareil du téléphone, ou en choisit. [onAdded] reçoit au plus [room] copies réduites, sans
 * position. Sans place, il ne reste que la question sur la galerie, si elle attend une réponse.
 */
@Composable
fun PhotoButtons(
    room: Int,
    onAdded: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    imports: PhotoImportViewModel = viewModel(factory = PhotoImportViewModel.Factory)
) {
    val uiState by imports.uiState.collectAsStateWithLifecycle()
    val choose = rememberGallery(imports::import)
    val take = rememberCamera(imports::importCapture)
    AddOrTrim(uiState.picked, room, imports, onAdded)
    if (uiState.isAskingToKeep) GalleryQuestion(imports::answerKeeping)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (room > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val button = Modifier.weight(1f)
                val takeText = if (uiState.isImporting) R.string.photo_importing else R.string.photo_take
                PhotoButton(takeText, !uiState.isImporting, button, take)
                PhotoButton(R.string.photo_choose, !uiState.isImporting, button, choose)
            }
        }
        uiState.problem?.let { ErrorMessage(stringResource(it.message)) }
    }
}

@Composable
private fun AddOrTrim(picked: List<String>, room: Int, imports: PhotoImportViewModel, onAdded: (List<String>) -> Unit) {
    if (picked.isEmpty()) return
    when {
        room == 0 -> NoRoomNotice(imports::cancel)

        picked.size > room ->
            BottomSheet(imports::cancel) { PhotoTrim(picked, room, imports.addressOf, imports::keepOnly) }

        else -> LaunchedEffect(picked) {
            onAdded(picked)
            imports.clear()
        }
    }
}

@Composable
fun NoRoomNotice(onDismiss: () -> Unit) = NoticeDialog(
    title = stringResource(R.string.photos_no_room_title),
    reason = stringResource(R.string.photos_no_room_reason),
    onDismiss = onDismiss
)

/** Posée à la première photo prise. Fermer vaut un refus : le réglage reste dans le profil. */
@Composable
private fun GalleryQuestion(onAnswer: (Boolean) -> Unit) = NoticeDialog(
    title = stringResource(R.string.gallery_title),
    reason = stringResource(R.string.gallery_reason),
    onDismiss = { onAnswer(false) },
    dismissText = R.string.gallery_skip,
    action = DialogChoice(R.string.gallery_keep) { onAnswer(true) }
)

@Composable
private fun PhotoButton(@StringRes text: Int, isEnabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    BeefButton(stringResource(text), onClick, modifier, isEnabled = isEnabled, style = ButtonStyle.QUIET)
}

@get:StringRes
val ImportProblem.message: Int
    get() = when (this) {
        ImportProblem.UNREADABLE -> R.string.photo_unreadable
        ImportProblem.NOT_IN_GALLERY -> R.string.gallery_failed
    }

package mg.beef.app.feature.album.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mg.beef.app.R
import mg.beef.app.core.ui.LightSystemIcons
import mg.beef.app.feature.album.domain.AlbumPhoto
import mg.beef.app.feature.crew.ui.ConfirmDialog
import mg.beef.app.feature.crew.ui.DialogChoice
import mg.beef.app.feature.session.domain.Crew

/** La photo ouverte, posée sur tout l'écran. [isOnTop] : aucune page ne la couvre. */
@Composable
fun AlbumOverlay(viewModel: AlbumViewModel, crew: Crew, opening: PhotoOpening, isOnTop: Boolean) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val shownId = opening.photoId ?: return
    val meal = uiState.meals?.find { meal -> meal.photos.any { it.id == shownId } }
    var deleted by rememberSaveable { mutableStateOf<String?>(null) }
    // Effacée par une autre personne pendant qu'on la regarde.
    LaunchedEffect(uiState.meals, meal) { if (uiState.meals != null && meal == null) opening.close() }
    if (meal == null) return
    LaunchedEffect(meal.mealId) { viewModel.onPhotoOpened(meal.mealId) }
    BackHandler(enabled = opening.isOpen && isOnTop, onBack = opening::close)
    if (opening.isOpen && isOnTop) LightSystemIcons()
    val actions = PhotoActions(
        onSave = viewModel::export,
        onDelete = { deleted = it.id },
        exportOf = { photo -> uiState.export?.takeIf { it.photoId == photo.id }?.state }
    )
    AlbumViewer(meal, crew, opening, actions)
    meal.photos.find { it.id == deleted }?.let { photo ->
        DeleteDialog(onKeep = { deleted = null }) {
            deleted = null
            opening.close()
            viewModel.delete(photo)
        }
    }
}

class PhotoActions(
    val onSave: (AlbumPhoto) -> Unit,
    val onDelete: (AlbumPhoto) -> Unit,
    val exportOf: (AlbumPhoto) -> ExportState?
)

@Composable
private fun DeleteDialog(onKeep: () -> Unit, onDelete: () -> Unit) = ConfirmDialog(
    title = R.string.photo_delete_title,
    reason = R.string.photo_delete_reason,
    main = DialogChoice(R.string.photo_delete_cancel, onKeep),
    other = DialogChoice(R.string.photo_delete, onDelete),
    onDismiss = onKeep
)

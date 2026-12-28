package mg.beef.app.feature.album.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mg.beef.app.R
import mg.beef.app.core.ui.ConfirmDialog
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.LightSystemIcons
import mg.beef.app.feature.album.domain.AlbumPhoto
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.session.domain.Crew

/** La photo ouverte, posée sur tout l'écran. [isOnTop] : aucune page ne la couvre. */
@Composable
fun AlbumOverlay(viewModel: AlbumViewModel, crew: Crew, opening: PhotoOpening, isOnTop: Boolean) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val shownId = opening.photoId ?: return
    val meal = uiState.meals?.find { meal -> meal.photos.any { it.id == shownId } }
    var shownPlace by remember { mutableStateOf<ShownPlace?>(null) }
    var deleted by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(uiState.meals, shownId) {
        val meals = uiState.meals ?: return@LaunchedEffect
        if (meal != null) {
            shownPlace = ShownPlace(meal.mealId, meal.photos.indexOfFirst { it.id == shownId }, meal.photos.size)
        } else {
            // Effacée par une autre personne pendant qu'on la regarde, si rien n'a pris sa place.
            shownPlace?.findIn(meals)?.let { opening.show(it.id) } ?: opening.close()
        }
    }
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

/** Une photo change d'identifiant quand son envoi finit : elle garde sa place dans le repas. */
private class ShownPlace(private val mealId: String, private val index: Int, private val count: Int) {
    fun findIn(meals: List<MealPhotos>): AlbumPhoto? =
        meals.find { it.mealId == mealId }?.photos?.takeIf { it.size == count }?.getOrNull(index)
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
    keep = DialogChoice(R.string.photo_delete_cancel, onKeep),
    destroy = DialogChoice(R.string.photo_delete_action, onDelete)
)

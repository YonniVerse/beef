package mg.beef.app.feature.meal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ConfirmDialog
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.LightSystemIcons
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealPhoto

/** Photos en grand, l'une après l'autre. La vignette tient la place tant que l'original n'est pas là. */
@Composable
fun PhotoViewer(meal: Meal, startId: String, onClose: () -> Unit, onDelete: (MealPhoto) -> Unit) {
    val photos = meal.photos
    var deletedId by rememberSaveable { mutableStateOf<String?>(null) }
    val pager = rememberPagerState(photos.indexOfFirst { it.id == startId }.coerceAtLeast(0)) { photos.size }
    BackHandler(onBack = onClose)
    LightSystemIcons()
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), key = { photos[it].id }) { page ->
            LargePhoto(photos[page], stringResource(R.string.photo_number, page + 1))
        }
        RoundButton(
            icon = R.drawable.ic_close,
            description = stringResource(R.string.close_action),
            onClick = onClose,
            modifier = Modifier.safeDrawingPadding().padding(16.dp)
        )
        val current = photos.getOrNull(pager.currentPage)
        if (current?.authorId == meal.selfId) {
            BeefButton(
                text = stringResource(R.string.photo_delete),
                onClick = { deletedId = current.id },
                modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(20.dp),
                style = ButtonStyle.QUIET_ON_TINT
            )
        }
    }
    photos.find { it.id == deletedId }?.let { photo ->
        DeletePhotoDialog(onKeep = { deletedId = null }) {
            onClose()
            onDelete(photo)
        }
    }
}

@Composable
private fun LargePhoto(photo: MealPhoto, description: String) {
    val thumbnail = rememberPhoto(photo.thumbnail)
    val shown = rememberPhoto(photo.full) ?: thumbnail ?: return
    Image(
        bitmap = shown.bitmap.asImageBitmap(),
        contentDescription = description,
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
fun DeletePhotoDialog(onKeep: () -> Unit, onDelete: () -> Unit) = ConfirmDialog(
    title = R.string.photo_delete_title,
    reason = R.string.photo_delete_reason,
    keep = DialogChoice(R.string.photo_delete_cancel, onKeep),
    destroy = DialogChoice(R.string.photo_delete_action, onDelete)
)

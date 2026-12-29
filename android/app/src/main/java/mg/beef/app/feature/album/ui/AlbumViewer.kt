package mg.beef.app.feature.album.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonState
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.HomeVeil
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.albumPhotoScrim
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.album.domain.AlbumPhoto
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.session.domain.Crew

private const val LARGE_FONT_SCALE = 1.3f
private val CloseDistance = 110.dp
private val CloseSpeed = 900.dp
private val CloseCorner = Modifier.safeDrawingPadding().padding(16.dp, 10.dp)

/** Les photos d'un repas en grand, une par geste. Tirer vers le bas referme vers la vignette. */
@Composable
fun AlbumViewer(meal: MealPhotos, crew: Crew, opening: PhotoOpening, actions: PhotoActions) {
    val photos = meal.photos
    val startPage = photos.indexOfFirst { it.id == opening.photoId }.coerceAtLeast(0)
    val pager = rememberPagerState(startPage) { photos.size }
    LaunchedEffect(pager, photos) {
        // Une photo effacée ailleurs raccourcit la liste avant que la page courante ne suive.
        snapshotFlow { pager.settledPage }.collect { page -> photos.getOrNull(page)?.let { opening.show(it.id) } }
    }
    val density = LocalDensity.current
    val closeLabel = stringResource(R.string.close_action)
    val dragDown = Modifier.draggable(
        state = rememberDraggableState(opening::dragBy),
        orientation = Orientation.Vertical,
        onDragStopped = { velocity ->
            with(density) { opening.release(velocity, CloseDistance.toPx(), CloseSpeed.toPx()) }
        }
    )
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(HomeVeil.backdrop, alpha = opening.veilAlpha(size.height)) }
            .then(dragDown)
            .semantics {
                dismiss(closeLabel) {
                    opening.close()
                    true
                }
            }
    ) {
        HorizontalPager(pager, Modifier.fillMaxSize(), key = { photos.getOrNull(it)?.id ?: it }) { page ->
            val photo = photos.getOrNull(page) ?: return@HorizontalPager
            LargePhoto(photo, stringResource(R.string.photo_position, page + 1, photos.size), opening)
        }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = opening.controlsAlpha(size.height) }) {
            RoundButton(R.drawable.ic_close, closeLabel, opening::close, CloseCorner)
            val page = pager.currentPage.coerceAtMost(photos.lastIndex)
            PhotoFooter(meal, page, crew, actions, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun LargePhoto(photo: AlbumPhoto, description: String, opening: PhotoOpening) {
    val thumbnail = rememberPhoto(photo.thumbnail)
    val shown = (rememberPhoto(photo.full) ?: thumbnail)?.bitmap
    Box(Modifier.fillMaxSize().semantics { contentDescription = description }) {
        if (shown == null) return@Box
        Image(
            bitmap = shown.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().growFromTile(opening, photo.id, shown.width.toFloat() / shown.height)
        )
    }
}

@Composable
private fun PhotoFooter(meal: MealPhotos, page: Int, crew: Crew, actions: PhotoActions, modifier: Modifier) {
    val photo = meal.photos[page]
    val export = actions.exportOf(photo)
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            // La photo passe derrière le texte : claire, elle le rendrait illisible.
            .albumPhotoScrim(HomeVeil.backdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(Modifier.semantics(mergeDescendants = true) { }) {
            Text(meal.placeName, color = TintedPage.text, style = BeefText.label)
            val state = if (photo.isSent) R.string.photo_position else R.string.photo_waiting
            val position = stringResource(state, page + 1, meal.photos.size)
            Text(stringResource(R.string.photo_added_by, position, crew.authorOf(photo)), color = TintedPage.text)
        }
        if (export == ExportState.FAILED) {
            Text(
                text = stringResource(R.string.photo_save_failed),
                color = TintedPage.text,
                style = BeefText.label,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        // Agrandis, les deux textes ne tiennent plus côte à côte : les boutons s'empilent.
        val buttonsPerRow = if (LocalDensity.current.fontScale > LARGE_FONT_SCALE) 1 else 2
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = buttonsPerRow
        ) {
            SaveButton(export, Modifier.weight(1f)) { actions.onSave(photo) }
            if (photo.isMine) {
                val delete = stringResource(R.string.photo_delete)
                BeefButton(delete, { actions.onDelete(photo) }, Modifier.weight(1f), style = ButtonStyle.QUIET_ON_TINT)
            }
        }
    }
}

@Composable
private fun SaveButton(export: ExportState?, modifier: Modifier, onSave: () -> Unit) {
    val (text, state) = when (export) {
        ExportState.RUNNING -> R.string.photo_saving to ButtonState.WAITING
        ExportState.SAVED -> R.string.photo_saved to ButtonState.DONE
        ExportState.FAILED, ExportState.SHARED, null -> R.string.photo_save to ButtonState.READY
    }
    BeefButton(
        text = stringResource(text),
        onClick = onSave,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        isEnabled = export != ExportState.RUNNING && export != ExportState.SAVED,
        style = ButtonStyle.ON_TINT,
        state = state
    )
}

@Composable
private fun Crew.authorOf(photo: AlbumPhoto): String = when {
    photo.isMine -> stringResource(R.string.photo_author_self)
    else -> members.find { it.id == photo.authorId }?.name ?: stringResource(R.string.photo_author_gone)
}

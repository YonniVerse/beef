package mg.beef.app.feature.meal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.LightSystemIcons
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.meal.domain.MealPhoto

private const val COLUMNS = 3

/** Vignettes carrées. [clickLabel] dit à TalkBack ce que fait l'appui. */
@Composable
fun PhotoGrid(
    photos: List<MealPhoto>,
    clickLabel: String,
    onClick: (MealPhoto) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        photos.chunked(COLUMNS).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { index, photo ->
                    val name = stringResource(R.string.photo_number, rowIndex * COLUMNS + index + 1)
                    // Une copie locale est deux fois plus grande que la vignette du serveur.
                    val size = if (photo.isSent) PhotoSize.MEDIUM else PhotoSize.THUMBNAIL
                    PhotoOrInitial(
                        path = photo.thumbnail,
                        name = "",
                        tone = ColorPair.FIELD.background,
                        size = size,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClickLabel = clickLabel) { onClick(photo) }
                            .semantics { contentDescription = name }
                    )
                }
                repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Photos en grand, l'une après l'autre. La vignette tient la place tant que l'original n'est pas là. */
@Composable
fun PhotoViewer(photos: List<MealPhoto>, startId: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val pager = rememberPagerState(photos.indexOfFirst { it.id == startId }.coerceAtLeast(0)) { photos.size }
    BackHandler(onBack = onClose)
    LightSystemIcons()
    Box(modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), key = { photos[it].id }) { page ->
            val photo = photos[page]
            val thumbnail = rememberPhoto(photo.thumbnail)
            val shown = rememberPhoto(photo.full) ?: thumbnail
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                shown?.let {
                    Image(
                        bitmap = it.bitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.photo_number, page + 1),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        RoundButton(
            icon = R.drawable.ic_close,
            description = stringResource(R.string.close_action),
            onClick = onClose,
            modifier = Modifier.safeDrawingPadding().padding(16.dp)
        )
    }
}

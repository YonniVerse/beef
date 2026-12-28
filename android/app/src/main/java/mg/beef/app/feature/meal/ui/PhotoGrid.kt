package mg.beef.app.feature.meal.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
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
private const val LEFT_OUT_ALPHA = 0.35f

/** Vignettes carrées. [clickLabel] dit à TalkBack ce que fait l'appui. [keptIds] : les photos gardées. */
@Composable
fun PhotoGrid(
    photos: List<MealPhoto>,
    clickLabel: String,
    onClick: (MealPhoto) -> Unit,
    modifier: Modifier = Modifier,
    keptIds: Set<String>? = null
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        photos.chunked(COLUMNS).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { index, photo ->
                    val name = stringResource(R.string.photo_number, rowIndex * COLUMNS + index + 1)
                    Thumbnail(photo, name, keptIds?.contains(photo.id), clickLabel, Modifier.weight(1f)) {
                        onClick(photo)
                    }
                }
                repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Thumbnail(
    photo: MealPhoto,
    name: String,
    isKept: Boolean?,
    clickLabel: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.BottomEnd,
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClickLabel = clickLabel, onClick = onClick)
            .semantics {
                contentDescription = name
                isKept?.let { selected = it }
            }
    ) {
        PhotoOrInitial(
            path = photo.thumbnail,
            name = "",
            tone = ColorPair.FIELD.background,
            // Une copie locale est deux fois plus grande que la vignette du serveur.
            size = if (photo.isSent) PhotoSize.MEDIUM else PhotoSize.THUMBNAIL,
            modifier = Modifier.fillMaxSize().alpha(if (isKept == false) LEFT_OUT_ALPHA else 1f)
        )
        if (isKept == true) PhotoMark(R.drawable.ic_check)
    }
}

/** Petit signe posé dans un coin de la photo, sur son propre fond pour rester lisible. */
@Composable
fun PhotoMark(@DrawableRes icon: Int, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = ColorPair.BODY.foreground,
        modifier = modifier.padding(8.dp).background(ColorPair.BODY.background, CircleShape).padding(3.dp).size(20.dp)
    )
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

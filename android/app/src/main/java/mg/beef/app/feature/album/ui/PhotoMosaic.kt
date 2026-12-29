package mg.beef.app.feature.album.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.HomeVeil
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.meal.ui.PhotoMark

const val MOSAIC_TILES = 3
private const val LARGE_SHARE = 2f
private val Gap = 4.dp
private val SingleHeight = 200.dp
private val PairHeight = 180.dp
private val MosaicHeight = 232.dp

/** Les photos d'un repas. La troisième dit le reste. */
@Composable
fun PhotoMosaic(meal: MealPhotos, opening: PhotoOpening, modifier: Modifier = Modifier) =
    MosaicFrame(meal.photos.size, modifier) { index, tile -> Tile(meal, index, opening, tile) }

/** Une photo prend la largeur, deux se la partagent, trois font une grande et deux petites. */
@Composable
fun MosaicFrame(photoCount: Int, modifier: Modifier = Modifier, tile: @Composable (Int, Modifier) -> Unit) {
    val shape = modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
    when (photoCount) {
        1 -> tile(0, shape.height(SingleHeight))

        2 -> Row(shape.height(PairHeight), Arrangement.spacedBy(Gap)) {
            repeat(2) { tile(it, Modifier.weight(1f).fillMaxHeight()) }
        }

        else -> Row(shape.height(MosaicHeight), Arrangement.spacedBy(Gap)) {
            tile(0, Modifier.weight(LARGE_SHARE).fillMaxHeight())
            Column(Modifier.weight(1f), Arrangement.spacedBy(Gap)) {
                for (index in 1 until MOSAIC_TILES) tile(index, Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Tile(meal: MealPhotos, index: Int, opening: PhotoOpening, modifier: Modifier) {
    val photo = meal.photos[index]
    val hiddenCount = if (index == MOSAIC_TILES - 1) meal.photos.size - MOSAIC_TILES else 0
    val position = if (photo.isSent) R.string.photo_position else R.string.photo_waiting
    val name = stringResource(position, index + 1, meal.photos.size)
    val description = if (hiddenCount == 0) name else stringResource(R.string.photo_position_more, name, hiddenCount)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .onGloballyPositioned { opening.tiles[photo.id] = it.boundsInRoot() }
            .pressable({ opening.open(photo.id) })
            .semantics { contentDescription = description }
    ) {
        // Seule la grande case a besoin de toute la vignette ; réduite, elle y serait floue.
        val isLarge = index == 0 && meal.photos.size != 2
        val size = when {
            // Une copie locale est deux fois plus grande que la vignette du serveur.
            !photo.isSent -> if (isLarge) PhotoSize.MEDIUM else PhotoSize.THUMBNAIL

            isLarge -> PhotoSize.FULL

            else -> PhotoSize.MEDIUM
        }
        PhotoOrInitial(photo.thumbnail, "", ColorPair.FIELD.background, Modifier.fillMaxSize(), size)
        if (!photo.isSent) PhotoMark(R.drawable.ic_waiting, Modifier.align(Alignment.BottomEnd))
        if (hiddenCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(HomeVeil.scrim.copy(alpha = HomeVeil.MID_ALPHA))
                    .clearAndSetSemantics { }
            ) {
                val more = stringResource(R.string.calendar_more, hiddenCount)
                Text(more, color = TintedPage.text, style = BeefText.sheetTitle)
            }
        }
    }
}

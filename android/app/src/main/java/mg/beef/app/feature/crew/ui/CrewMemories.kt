package mg.beef.app.feature.crew.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.HomeVeil
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.SectionAction
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.album.domain.AlbumPhoto
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.album.ui.MOSAIC_TILES
import mg.beef.app.feature.album.ui.MosaicFrame
import mg.beef.app.feature.goal.ui.GoalsUiState
import mg.beef.app.feature.profile.domain.CrewFigures

/** Ce que la bande a vécu : ses dernières photos, qui mènent à l'album, puis ses chiffres en une phrase. */
@Composable
fun CrewMemories(uiState: GoalsUiState, onOpenAlbum: () -> Unit) {
    val figures = uiState.figures ?: return
    val photos = uiState.meals.coverPhotos()
    val album = SectionAction(R.string.album_tab, onOpenAlbum).takeIf { photos.isNotEmpty() }
    Section(stringResource(R.string.crew_memories), action = album) {
        if (figures.mealCount == 0) {
            Text(stringResource(R.string.crew_memories_empty), color = ColorPair.SECONDARY.foreground)
            return@Section
        }
        if (photos.isNotEmpty()) {
            // Le lien « Album » dit déjà tout à TalkBack.
            PhotoCover(photos, Modifier.clearAndSetSemantics { }.pressable(onOpenAlbum).padding(bottom = 16.dp))
        }
        Text(
            text = pluralStringResource(R.plurals.crew_meals, figures.mealCount, figures.mealCount),
            style = BeefText.screenTitle
        )
        Text(figures.sentence(), Modifier.padding(top = 6.dp), color = ColorPair.SECONDARY.foreground)
    }
}

/** Une photo de chaque repas d'abord, du plus récent au plus ancien : la mosaïque raconte plusieurs sorties. */
private fun List<MealPhotos>.coverPhotos(): List<AlbumPhoto> =
    mapNotNull { it.photos.firstOrNull() } + flatMap { it.photos.drop(1) }

@Composable
private fun PhotoCover(photos: List<AlbumPhoto>, modifier: Modifier) =
    MosaicFrame(photos.size, modifier) { index, tile ->
        Box(tile, contentAlignment = Alignment.Center) {
            val size = if (index == 0) PhotoSize.FULL else PhotoSize.MEDIUM
            PhotoOrInitial(photos[index].thumbnail, "", ColorPair.FIELD.background, Modifier.fillMaxSize(), size)
            val hiddenCount = photos.size - MOSAIC_TILES
            if (index == MOSAIC_TILES - 1 && hiddenCount > 0) {
                Box(Modifier.fillMaxSize().background(HomeVeil.scrim.copy(alpha = HomeVeil.MID_ALPHA)))
                Text(
                    text = stringResource(R.string.calendar_more, hiddenCount),
                    color = TintedPage.text,
                    style = BeefText.sheetTitle
                )
            }
        }
    }

/** « 3 plats goûtés dans 2 lieux, et 6 photos. » */
@Composable
private fun CrewFigures.sentence(): String {
    val dishes = pluralStringResource(R.plurals.profile_dishes, dishCount, dishCount)
    val places = pluralStringResource(R.plurals.crew_places, placeCount, placeCount)
    if (photoCount == 0) return stringResource(R.string.crew_memories_detail, dishes, places)
    val photos = pluralStringResource(R.plurals.photo_count, photoCount, photoCount)
    return stringResource(R.string.crew_memories_detail_photos, dishes, places, photos)
}

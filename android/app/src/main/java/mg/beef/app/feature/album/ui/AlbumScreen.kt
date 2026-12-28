package mg.beef.app.feature.album.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.outing.ui.dayTitle

/** Les photos de la bande, repas par repas. */
@Composable
fun AlbumScreen(viewModel: AlbumViewModel, opening: PhotoOpening, modifier: Modifier = Modifier) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Pas encore lu : ne pas dire que l'album est vide.
    val meals = uiState.meals ?: return
    if (meals.isEmpty()) {
        Text(stringResource(R.string.album_empty), modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp))
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
        modifier = modifier.fillMaxSize()
    ) {
        items(meals, key = { it.mealId }) { MealAlbum(it, opening) }
    }
}

@Composable
private fun MealAlbum(meal: MealPhotos, opening: PhotoOpening) {
    Column {
        Column(Modifier.padding(horizontal = 4.dp).semantics(mergeDescendants = true) { heading() }) {
            Text(meal.placeName, style = BeefText.cardTitle)
            Text(meal.day.dayTitle(), color = ColorPair.SECONDARY.foreground)
        }
        PhotoMosaic(meal, opening, Modifier.padding(top = 10.dp))
    }
}

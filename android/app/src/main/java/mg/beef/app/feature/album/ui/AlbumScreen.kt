package mg.beef.app.feature.album.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.meal.ui.PhotoImportUiState
import mg.beef.app.feature.meal.ui.PhotoImportViewModel
import mg.beef.app.feature.meal.ui.rememberGallery

/** Les photos de la bande, repas par repas, et de quoi en ajouter. */
@Composable
fun AlbumScreen(
    viewModel: AlbumViewModel,
    opening: PhotoOpening,
    modifier: Modifier = Modifier,
    imports: PhotoImportViewModel = viewModel(factory = PhotoImportViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val importing by imports.uiState.collectAsStateWithLifecycle()
    // Avant toute sortie : le sélecteur peut rendre ses photos à une app qui vient de se rouvrir.
    val openGallery = rememberGallery(imports::import)
    val listState = rememberLazyListState()
    var fedMealId by remember { mutableStateOf<String?>(null) }
    // Pas encore lu : ne pas dire que l'album est vide.
    val meals = uiState.meals ?: return
    val shown = meals.filter { it.photos.isNotEmpty() }
    val onAdd = { mealId: String? ->
        imports.aim(mealId)
        openGallery()
    }
    AddPhotosSheet(meals, imports) { mealId, photoIds ->
        viewModel.add(mealId, photoIds)
        fedMealId = mealId
    }
    ShowFedMeal(fedMealId, shown, listState, onShown = { fedMealId = null })
    if (shown.isEmpty()) {
        EmptyAlbum(meals, importing, onAdd = { onAdd(null) }, modifier)
    } else {
        MealAlbums(shown, meals.any { it.photoRoom > 0 }, importing, opening, listState, onAdd, modifier)
    }
}

/** Les photos ajoutées à un vieux repas sont plus bas : l'album y descend, sinon rien ne semblerait s'être passé. */
@Composable
private fun ShowFedMeal(mealId: String?, shown: List<MealPhotos>, listState: LazyListState, onShown: () -> Unit) {
    val index = shown.indexOfFirst { it.mealId == mealId }
    LaunchedEffect(mealId, index) {
        if (index < 0) return@LaunchedEffect
        val isVisible = listState.layoutInfo.visibleItemsInfo.any { it.key == mealId }
        // Le bouton du haut occupe la première place.
        if (!isVisible && BeefMotion.isAllowed()) listState.animateScrollToItem(index + 1)
        if (!isVisible && !BeefMotion.isAllowed()) listState.scrollToItem(index + 1)
        onShown()
    }
}

@Composable
private fun MealAlbums(
    meals: List<MealPhotos>,
    canAdd: Boolean,
    importing: PhotoImportUiState,
    opening: PhotoOpening,
    listState: LazyListState,
    onAdd: (String?) -> Unit,
    modifier: Modifier
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        item(key = "add") { if (canAdd) AddPhotosButton(importing, ButtonStyle.QUIET, onAdd = { onAdd(null) }) }
        items(meals, key = {
            it.mealId
        }) { meal -> MealAlbum(meal, importing, opening, onAdd = { onAdd(meal.mealId) }) }
    }
}

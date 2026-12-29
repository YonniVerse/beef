package mg.beef.app.feature.album.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonState
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.meal.ui.PhotoImportUiState
import mg.beef.app.feature.meal.ui.dayText
import mg.beef.app.feature.meal.ui.message

/** Un repas de l'album. Ce qui se passe pendant un ajout se dit là où on l'a demandé. */
@Composable
fun MealAlbum(meal: MealPhotos, importing: PhotoImportUiState, opening: PhotoOpening, onAdd: () -> Unit) {
    val isTarget = importing.mealId == meal.mealId
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            MealTitle(meal, isPreparing = isTarget && importing.isImporting, Modifier.weight(1f))
            if (meal.photoRoom > 0) {
                RoundButton(R.drawable.ic_add, stringResource(R.string.photos_add_to_meal), onAdd)
            }
        }
        if (isTarget) importing.problem?.let { ErrorMessage(stringResource(it.message)) }
        PhotoMosaic(meal, opening)
    }
}

@Composable
private fun MealTitle(meal: MealPhotos, isPreparing: Boolean, modifier: Modifier) {
    val waitingCount = meal.photos.count { !it.isSent }
    val state = when {
        isPreparing -> stringResource(R.string.photo_importing)
        waitingCount > 0 -> pluralStringResource(R.plurals.photos_waiting, waitingCount, waitingCount)
        else -> null
    }
    Column(modifier.semantics(mergeDescendants = true) { heading() }) {
        Text(meal.placeName, style = BeefText.cardTitle)
        Text(meal.eatenAt.dayText(), color = ColorPair.SECONDARY.foreground)
        state?.let { Text(it, color = ColorPair.SECONDARY.foreground) }
    }
}

@Composable
fun AddPhotosButton(importing: PhotoImportUiState, style: ButtonStyle, onAdd: () -> Unit) {
    val isPreparing = importing.isImporting && importing.mealId == null
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BeefButton(
            text = stringResource(if (isPreparing) R.string.photo_importing else R.string.photos_add),
            onClick = onAdd,
            isEnabled = !importing.isImporting,
            style = style,
            state = if (isPreparing) ButtonState.WAITING else ButtonState.READY,
            icon = R.drawable.ic_image
        )
        if (importing.mealId == null) importing.problem?.let { ErrorMessage(stringResource(it.message)) }
    }
}

/** Aucune photo : ajouter la première est la seule chose à faire, si un repas peut la recevoir. */
@Composable
fun EmptyAlbum(
    meals: List<MealPhotos>,
    importing: PhotoImportUiState,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canAdd = meals.any { it.photoRoom > 0 }
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(stringResource(emptyReason(hasMeals = meals.isNotEmpty(), canAdd)), Modifier.fillMaxWidth())
        if (canAdd) AddPhotosButton(importing, ButtonStyle.MAIN, onAdd)
    }
}

@StringRes
private fun emptyReason(hasMeals: Boolean, canAdd: Boolean): Int = when {
    canAdd -> R.string.album_empty
    hasMeals -> R.string.album_not_there
    else -> R.string.album_no_meal
}

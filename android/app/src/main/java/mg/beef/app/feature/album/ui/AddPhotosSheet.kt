package mg.beef.app.feature.album.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.LinkRow
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.album.domain.AddingStep
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.album.domain.stepFor
import mg.beef.app.feature.meal.ui.NoRoomNotice
import mg.beef.app.feature.meal.ui.PhotoImportViewModel
import mg.beef.app.feature.meal.ui.PhotoTrim
import mg.beef.app.feature.outing.ui.momentText

/** On ajoute surtout les photos d'un repas récent. */
private const val SHORT_LIST = 5

/** Les photos sont prêtes : demande ce qui manque, puis les ajoute. Fermer y renonce. */
@Composable
fun AddPhotosSheet(meals: List<MealPhotos>, imports: PhotoImportViewModel, onAdd: (String, List<String>) -> Unit) {
    val uiState by imports.uiState.collectAsStateWithLifecycle()
    val picked = uiState.picked
    if (picked.isEmpty()) return
    when (val step = meals.stepFor(picked.size, uiState.mealId)) {
        is AddingStep.Ready -> LaunchedEffect(picked, step.mealId) {
            onAdd(step.mealId, picked)
            imports.clear()
        }

        is AddingStep.ChooseMeal ->
            BottomSheet(imports::cancel) { MealChoice(step.meals, picked.size, imports::aim) }

        is AddingStep.KeepSome -> BottomSheet(imports::cancel) {
            PhotoTrim(picked, step.meal.photoRoom, imports.addressOf, imports::keepOnly)
        }

        AddingStep.NoRoom -> NoRoomNotice(imports::cancel)
    }
}

@Composable
private fun MealChoice(meals: List<MealPhotos>, photoCount: Int, onChoose: (String) -> Unit) {
    var shownCount by rememberSaveable { mutableIntStateOf(SHORT_LIST) }
    Text(stringResource(R.string.photos_which_meal), Modifier.semantics { heading() }, style = BeefText.sheetTitle)
    Column {
        meals.take(shownCount).forEachIndexed { index, meal ->
            if (index > 0) RowDivider()
            // L'heure sépare deux repas du même jour au même endroit.
            val moment = meal.eatenAt.momentText()
            val room = pluralStringResource(R.plurals.photos_room, meal.photoRoom, meal.photoRoom)
            val detail = if (photoCount > meal.photoRoom) "$moment\n$room" else moment
            LinkRow(meal.placeName, detail, onOpen = { onChoose(meal.mealId) }, showArrow = true)
        }
    }
    if (meals.size > shownCount) {
        TextLink(stringResource(R.string.photos_older_meals), onClick = { shownCount += 2 * SHORT_LIST })
    }
}

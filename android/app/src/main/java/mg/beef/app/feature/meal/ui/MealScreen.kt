package mg.beef.app.feature.meal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealStage

/** Ce qui se pose par-dessus la page du repas. */
private enum class MealPane { RATING, REVEAL }

/** Un repas : ce qu'on a mangé, sa note, puis celles de tous. [startsWithRating] ouvre d'abord la note. */
@Composable
fun MealScreen(
    mealId: String,
    startsWithRating: Boolean,
    onClose: () -> Unit,
    onOpenPlace: (String) -> Unit,
    viewModel: MealViewModel = viewModel(factory = MealViewModel.factory(mealId))
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pane by rememberSaveable { mutableStateOf(MealPane.RATING.takeIf { startsWithRating }) }
    var viewedPhotoId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(uiState) { if (uiState.isLoaded && uiState.meal == null) onClose() }
    val meal = uiState.meal ?: return
    BackHandler(enabled = pane != null) { pane = null }
    val photoId = viewedPhotoId
    when {
        photoId != null && meal.photos.isNotEmpty() ->
            PhotoViewer(meal.photos, photoId, onClose = { viewedPhotoId = null })

        pane == MealPane.RATING -> RatingScreen(meal, onClose = { pane = null }) { draft ->
            viewModel.rate(draft)
            pane = null
        }

        pane == MealPane.REVEAL -> RevealScreen(meal, viewModel::onRevealSeen, onClose = { pane = null })

        else -> PageFrame(
            title = meal.placeName,
            onClose = onClose,
            action = { MealAction(meal, onOpen = { pane = it }) }
        ) {
            MealContent(meal, onOpenPlace, onViewPhoto = { viewedPhotoId = it }, viewModel::addPhotos)
        }
    }
}

/** Une seule action à la fois, celle que l'état du repas appelle. */
@Composable
private fun MealAction(meal: Meal, onOpen: (MealPane) -> Unit) {
    when {
        meal.stage == MealStage.TO_RATE ->
            BeefButton(stringResource(R.string.rating_open), onClick = { onOpen(MealPane.RATING) })

        meal.stage == MealStage.REVEALED && !meal.isRevealSeen ->
            BeefButton(stringResource(R.string.reveal_open), onClick = { onOpen(MealPane.REVEAL) })

        meal.canCorrectRating -> BeefButton(
            text = stringResource(R.string.rating_correct),
            onClick = { onOpen(MealPane.RATING) },
            style = ButtonStyle.QUIET
        )
    }
}

@Composable
private fun MealContent(
    meal: Meal,
    onOpenPlace: (String) -> Unit,
    onViewPhoto: (String) -> Unit,
    onAddPhotos: (List<String>) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(22.dp),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.meal_moment, meal.eatenAt.dayText(), meal.eatenAt.hourText()))
            MealFactLines(meal)
        }
        MealStatus(meal)
        // Les notes attendent d'être retournées, même déjà reçues.
        if (meal.stage == MealStage.REVEALED && meal.isRevealSeen) RevealedRatings(meal) else MealDishes(meal)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.photos_title), style = BeefText.cardTitle)
            PhotoGrid(meal.photos, stringResource(R.string.photo_open), onClick = { onViewPhoto(it.id) })
            if (meal.photos.any { !it.isSent }) Text(stringResource(R.string.photos_pending))
            if (meal.isMine && meal.photos.size < MAX_PHOTOS) PhotoButtons(onAddPhotos)
        }
        BeefButton(stringResource(R.string.outing_open_place), { onOpenPlace(meal.placeId) }, style = ButtonStyle.QUIET)
    }
}

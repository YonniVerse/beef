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
import mg.beef.app.feature.meal.domain.RatingDraft
import mg.beef.app.feature.meal.domain.Reveal
import mg.beef.app.feature.meal.domain.canCorrectRating
import mg.beef.app.feature.meal.domain.canFill
import mg.beef.app.feature.meal.domain.canJoin
import mg.beef.app.feature.meal.domain.photoRoom
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew

/** Un repas : ce que chacun a mangé, sa note, puis celles de tous. [startsWithRating] ouvre d'abord la note. */
@Composable
fun MealScreen(
    mealId: String,
    startsWithRating: Boolean,
    places: List<Place>,
    crew: Crew,
    exits: MealExits,
    viewModel: MealViewModel = viewModel(factory = MealViewModel.factory(mealId))
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pane by rememberSaveable(stateSaver = MealPaneSaver) {
        mutableStateOf(MealPane.Rating.takeIf { startsWithRating })
    }
    LaunchedEffect(uiState) { if (uiState.isLoaded && uiState.meal == null) exits.onClose() }
    val meal = uiState.meal ?: return
    // Un repas ouvert sans plat n'a rien à noter : la note ne doit pas surgir plus tard, si l'on m'a dépanné.
    LaunchedEffect(Unit) { if (pane?.let(meal::accepts) == false) pane = null }
    val shown = pane?.takeIf { meal.accepts(it) }
    BackHandler(enabled = shown != null) { pane = null }
    val close = { pane = null }
    when (shown) {
        null -> PageFrame(meal.placeName, exits.onClose, action = { MealAction(meal, viewModel) { pane = it } }) {
            MealContent(meal, crew, viewModel, exits.onOpenPlace, onOpen = { pane = it })
        }

        MealPane.Rating -> {
            val start = viewModel.ratingDraft ?: RatingDraft.of(meal.myRating)
            val save = { draft: RatingDraft ->
                viewModel.rate(draft)
                pane = null
            }
            RatingScreen(meal, RatingEntry(start, viewModel::keepRating, save), close)
        }

        MealPane.Reveal -> RevealScreen(meal, crew, viewModel::onRevealSeen, close)

        MealPane.Facts -> FactsScreen(meal, uiState.spots, close) { facts ->
            viewModel.correct(facts)
            pane = null
        }

        is MealPane.Share -> {
            val menu = places.find { it.id == meal.placeId }?.dishes.orEmpty()
            ShareScreen(meal, shown.personId, menu, close, { exits.onAddDish(meal.placeId) }) { dishes ->
                viewModel.fillShare(shown.personId, dishes)
                // Mes plats choisis, il reste à les noter.
                pane = MealPane.Rating.takeIf { shown.personId == meal.selfId && dishes.isNotEmpty() }
            }
        }

        is MealPane.Photo -> PhotoViewer(meal, shown.photoId, close, viewModel::deletePhoto)
    }
}

/** Le repas a pu changer pendant qu'une page était ouverte : elle se ferme si elle n'a plus de sens. */
private fun Meal.accepts(pane: MealPane): Boolean = when (pane) {
    MealPane.Rating -> stage == MealStage.TO_RATE || canCorrectRating
    MealPane.Reveal -> stage == MealStage.REVEALED
    MealPane.Facts -> self != null
    is MealPane.Share -> canFill(pane.personId)
    is MealPane.Photo -> photos.isNotEmpty()
}

/** Une seule action à la fois, celle que l'état du repas appelle. */
@Composable
private fun MealAction(meal: Meal, viewModel: MealViewModel, onOpen: (MealPane) -> Unit) {
    when {
        meal.canJoin -> BeefButton(stringResource(R.string.presence_join), { viewModel.setPresence(isPresent = true) })

        meal.stage == MealStage.TO_FILL ->
            BeefButton(stringResource(R.string.share_open), { onOpen(MealPane.Share(meal.selfId)) })

        meal.stage == MealStage.TO_RATE -> {
            val isStarted = meal.myRating != null || viewModel.ratingDraft != null
            val text = if (!isStarted) R.string.rating_open else R.string.rating_finish
            BeefButton(stringResource(text), { onOpen(MealPane.Rating) })
        }

        meal.stage == MealStage.REVEALED && !meal.isRevealSeen ->
            BeefButton(stringResource(R.string.meal_reveal_open), { onOpen(MealPane.Reveal) })

        meal.canCorrectRating ->
            BeefButton(stringResource(R.string.rating_correct), { onOpen(MealPane.Rating) }, style = ButtonStyle.QUIET)
    }
}

@Composable
private fun MealContent(
    meal: Meal,
    crew: Crew,
    viewModel: MealViewModel,
    onOpenPlace: (String) -> Unit,
    onOpen: (MealPane) -> Unit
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
        if (meal.stage == MealStage.REVEALED && meal.isRevealSeen) {
            RevealedRatings(meal, crew)
        } else {
            PeopleDishes(meal, crew, onFill = { onOpen(MealPane.Share(it)) }, onTakeToo = viewModel::takeToo)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.photos_title), style = BeefText.cardTitle)
            PhotoGrid(meal.photos, stringResource(R.string.photo_open), onClick = { onOpen(MealPane.Photo(it.id)) })
            if (meal.photos.any { !it.isSent }) Text(stringResource(R.string.photos_pending))
            PhotoButtons(meal.photoRoom, viewModel::addPhotos)
        }
        MealOptions(meal, viewModel, onOpenPlace, onCorrect = { onOpen(MealPane.Facts) })
    }
}

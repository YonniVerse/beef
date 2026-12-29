package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.drop
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealStage
import mg.beef.app.feature.meal.domain.photoRoom
import mg.beef.app.feature.session.domain.Crew

/** Où et quand, la table ou les notes ouvertes, puis les photos. */
@Composable
fun MealContent(meal: Meal, crew: Crew, viewModel: MealViewModel, onOpen: (MealPane) -> Unit) {
    MealHeading(meal)
    // Les notes attendent d'être retournées, même déjà reçues.
    if (meal.stage == MealStage.REVEALED && meal.isRevealSeen) {
        RevealedRatings(meal, crew)
    } else {
        TableDishes(meal, crew, TableActions({ onOpen(MealPane.Share(it)) }, viewModel::joinPlate))
    }
    MealStatus(meal)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.photos_title), Modifier.semantics { heading() }, style = BeefText.cardTitle)
        PhotoGrid(
            // La première est déjà en haut de la page.
            photos = meal.photos.drop(1),
            clickLabel = stringResource(R.string.photo_open),
            onClick = { onOpen(MealPane.Photo(it.id)) },
            firstNumber = 2
        )
        if (meal.photos.any { !it.isSent }) Text(stringResource(R.string.photos_pending))
        PhotoButtons(meal.photoRoom, viewModel::addPhotos)
    }
}

@Composable
private fun MealHeading(meal: Meal) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(meal.placeName, Modifier.semantics { heading() }, style = BeefText.screenTitle)
        val moment = stringResource(R.string.meal_moment, meal.eatenAt.dayText(), meal.eatenAt.hourText())
        val mode = stringResource(meal.mode.label).replaceFirstChar(Char::lowercase)
        Text(stringResource(R.string.meal_moment_mode, moment, mode), color = ColorPair.SECONDARY.foreground)
        MealFactLines(meal)
    }
}

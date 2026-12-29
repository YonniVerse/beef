package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PhotoPlate
import mg.beef.app.core.ui.PlaceTones
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDish

private val PlateSize = 230.dp

/** Un plat tout seul : son assiette, le mot de la note en grand, et cinq boutons ronds. */
@Composable
fun DishRating(meal: Meal, dish: MealDish, score: Int?, onSelect: (Int) -> Unit) {
    val words = scoreWords()
    Column(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Text(
            text = stringResource(R.string.rating_dish_title, dish.name),
            modifier = Modifier.semantics { heading() },
            style = BeefText.screenTitle,
            textAlign = TextAlign.Center
        )
        PhotoPlate(
            photo = meal.photos.firstOrNull()?.thumbnail,
            name = dish.name,
            tone = PlaceTones.restaurant,
            modifier = Modifier.size(PlateSize),
            rim = 9.dp
        )
        Text(
            text = score?.let { words[it - 1] } ?: stringResource(R.string.rating_dish_hint),
            // Le bouton touché dit déjà la note.
            modifier = Modifier.clearAndSetSemantics { },
            color = if (score == null) ColorPair.SECONDARY.foreground else ColorPair.BODY.foreground,
            style = BeefText.placeTitle,
            textAlign = TextAlign.Center
        )
        ScoreButtons(dish.name, words, score, onSelect)
        Text(meal.secretText(), color = ColorPair.SECONDARY.foreground, textAlign = TextAlign.Center)
    }
}

/** Quand ma note se verra. À deux seulement, on peut nommer l'autre : au-delà, il faut que tout le monde ait noté. */
@Composable
private fun Meal.secretText(): String {
    val other = people.filter { it.id != selfId }.singleOrNull()
    return when {
        missingRaters.isEmpty() -> stringResource(R.string.rating_last)
        other != null -> stringResource(R.string.rating_secret_pair, other.name)
        else -> stringResource(R.string.rating_secret)
    }
}

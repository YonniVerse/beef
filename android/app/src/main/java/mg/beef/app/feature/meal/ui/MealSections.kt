package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.MealRating
import mg.beef.app.feature.meal.domain.MealStage
import mg.beef.app.feature.meal.domain.criteria
import mg.beef.app.feature.menu.ui.ariary
import mg.beef.app.feature.menu.ui.formatScore

/** Mode, attente, frais et endroit : des faits, visibles tout de suite. */
@Composable
fun MealFactLines(meal: Meal) {
    val facts = meal.facts
    val lines = listOfNotNull(
        stringResource(meal.mode.label),
        facts.spotName?.let { stringResource(R.string.fact_spot, it) },
        facts.waitMinutes?.let { stringResource(R.string.fact_wait, it) },
        facts.packagingFee?.let { stringResource(R.string.fact_packaging, ariary(it)) },
        facts.deliveryFee?.let { stringResource(R.string.fact_delivery, ariary(it)) }
    )
    lines.forEach { Text(it, color = ColorPair.SECONDARY.foreground) }
}

/** Dit ce qu'on attend, et de qui. Ce que le serveur cache n'est jamais supposé. */
@Composable
fun MealStatus(meal: Meal) {
    val missing = meal.missingRaters.joinToString { it.name }
    val deadline = meal.revealsAt?.let { stringResource(R.string.meal_moment, it.dayInSentence(), it.hourText()) }
    val text = when {
        meal.stage == MealStage.TO_RATE -> stringResource(R.string.status_to_rate)
        meal.stage == MealStage.REVEALED && meal.isRevealSeen -> return
        meal.stage == MealStage.REVEALED -> stringResource(R.string.status_revealed)
        !meal.isSent -> stringResource(R.string.status_meal_pending)
        meal.pendingRating != null -> stringResource(R.string.status_rating_pending)
        missing.isEmpty() || deadline == null -> stringResource(R.string.status_waiting_server)
        else -> pluralStringResource(R.plurals.status_waiting, meal.missingRaters.size, missing, deadline)
    }
    Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = BeefText.action)
}

@Composable
fun MealDishes(meal: Meal) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.meal_dishes_title), style = BeefText.cardTitle)
        meal.dishes.forEach { dish ->
            Column {
                Text(dish.title(), style = BeefText.label)
                Text(meal.namesOf(dish.eaterIds), color = ColorPair.SECONDARY.foreground)
            }
        }
    }
}

/** Le goût de chacun par plat, puis les autres critères et les avis. */
@Composable
fun RevealedRatings(meal: Meal) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(stringResource(R.string.ratings_title), style = BeefText.cardTitle)
        meal.dishes.forEach { dish ->
            Column {
                Text(dish.title(), style = BeefText.label)
                dish.eaterIds.forEach { eaterId ->
                    val taste = meal.ratings.find { it.userId == eaterId }?.tastes?.get(dish.id)
                    ScoreLine(meal.namesOf(listOf(eaterId)), taste)
                }
            }
        }
        meal.people.forEach { person ->
            val rating = meal.ratings.find { it.userId == person.id }
            if (rating != null) PersonRating(person.name, rating, meal)
        }
    }
}

@Composable
private fun PersonRating(name: String, rating: MealRating, meal: Meal) {
    Column {
        Text(stringResource(R.string.ratings_of, name), style = BeefText.label)
        meal.mode.criteria.forEach { ScoreLine(stringResource(it.label), rating.scores[it]) }
        if (rating.comment.isNotEmpty()) Text(stringResource(R.string.ratings_comment, rating.comment))
    }
}

@Composable
private fun ScoreLine(label: String, score: Int?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = ColorPair.SECONDARY.foreground)
        Text(
            text = score?.let { formatScore(it.toDouble()) } ?: stringResource(R.string.score_missing),
            style = if (score == null) BeefText.body else BeefText.rating
        )
    }
}

@Composable
private fun MealDish.title(): String = listOfNotNull(name, sizeLabel, price?.let { ariary(it) }).joinToString()

private fun Meal.namesOf(ids: List<String>): String = people.filter { it.id in ids }.joinToString { it.name }

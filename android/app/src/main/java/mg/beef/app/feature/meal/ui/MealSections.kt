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
import mg.beef.app.feature.meal.domain.MealPerson
import mg.beef.app.feature.meal.domain.MealStage
import mg.beef.app.feature.meal.domain.criteria
import mg.beef.app.feature.menu.ui.ariary
import mg.beef.app.feature.menu.ui.formatScore

/** Mode, attente, frais et endroit : des faits, visibles tout de suite. */
@Composable
fun MealFactLines(meal: Meal) {
    val facts = meal.extras
    val lines = listOfNotNull(
        stringResource(meal.mode.label),
        meal.spotName?.let { stringResource(R.string.fact_spot, it) },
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
        meal.stage == MealStage.TO_FILL ->
            stringResource(if (meal.isRevealed) R.string.status_to_fill_late else R.string.status_to_fill)

        meal.stage == MealStage.TO_RATE -> toRateText(meal)

        meal.stage == MealStage.REVEALED && meal.isRevealSeen -> return

        meal.stage == MealStage.REVEALED -> stringResource(R.string.status_revealed)

        !meal.isSent -> stringResource(R.string.status_meal_pending)

        meal.pendingRating != null -> stringResource(R.string.status_rating_pending)

        missing.isEmpty() || deadline == null -> stringResource(R.string.status_waiting_server)

        else -> pluralStringResource(R.plurals.status_waiting, meal.missingRaters.size, missing, deadline)
    }
    Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = BeefText.action)
}

/** Une note commencée dont un plat a changé depuis ne demande que ce qui manque. */
@Composable
private fun toRateText(meal: Meal): String {
    val missing = meal.dishesToRate.joinToString { it.name }
    return when {
        meal.myRating != null -> stringResource(R.string.status_to_finish, missing)
        meal.isRevealed -> stringResource(R.string.status_to_rate_late)
        else -> stringResource(R.string.status_to_rate)
    }
}

/** Par personne : ses plats avec leur goût, le reste du repas et son avis. */
@Composable
fun RevealedRatings(meal: Meal) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(stringResource(R.string.ratings_title), style = BeefText.cardTitle)
        meal.people.forEach { person -> PersonRating(person, meal) }
    }
}

@Composable
private fun PersonRating(person: MealPerson, meal: Meal) {
    val rating = meal.ratings.find { it.userId == person.id }
    Column {
        Text(person.name, style = BeefText.action)
        if (person.dishes.isEmpty()) Text(stringResource(R.string.share_empty), color = ColorPair.SECONDARY.foreground)
        person.dishes.forEach { ScoreLine(it.title(), rating?.tastes?.get(it.id)) }
        if (rating == null) return@Column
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

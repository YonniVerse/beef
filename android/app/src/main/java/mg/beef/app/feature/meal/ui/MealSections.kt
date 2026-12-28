package mg.beef.app.feature.meal.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealStage
import mg.beef.app.feature.menu.ui.ariary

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

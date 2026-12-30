package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.Mood
import mg.beef.app.feature.meal.domain.PersonScore
import mg.beef.app.feature.meal.domain.Verdict
import mg.beef.app.feature.meal.domain.comments
import mg.beef.app.feature.meal.domain.scoresByCriterion
import mg.beef.app.feature.meal.domain.scoresByDish
import mg.beef.app.feature.meal.domain.verdict
import mg.beef.app.feature.notification.ui.detail
import mg.beef.app.feature.notification.ui.title
import mg.beef.app.feature.session.domain.Crew

/** Les notes de tous, une carte par plat puis par critère : les visages disent d'un coup qui est d'accord. */
@Composable
fun RevealedRatings(meal: Meal, crew: Crew, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(meal.verdict().text(), Modifier.semantics { heading() }, style = BeefText.sheetTitle)
        meal.scoresByDish().forEach { row ->
            val eaters = eatersText(row.scores.size).takeIf { row.scores.size > 1 }
            ScoreCard(row.dish.name, eaters, row.scores, scoreWords(), crew)
        }
        meal.people.filter { it.dishes.isEmpty() }.forEach {
            Text(stringResource(R.string.share_empty, it.name), color = ColorPair.SECONDARY.foreground)
        }
        PartTitle(R.string.rating_meal_title)
        meal.scoresByCriterion().forEach { row ->
            ScoreCard(stringResource(row.criterion.label), null, row.scores, scoreWords(row.criterion), crew)
        }
        val comments = meal.comments()
        if (comments.isNotEmpty()) PartTitle(R.string.ratings_comments_title)
        comments.forEach { comment ->
            RatingCard {
                Text(comment.name, color = ColorPair.SECONDARY_FIELD.foreground, style = BeefText.label)
                Text(stringResource(R.string.ratings_comment, comment.text), color = ColorPair.FIELD.foreground)
            }
        }
    }
}

@Composable
private fun PartTitle(title: Int) =
    Text(stringResource(title), Modifier.padding(top = 10.dp).semantics { heading() }, style = BeefText.cardTitle)

@Composable
internal fun Verdict.text(): String = when (mood) {
    Mood.SPLIT -> stringResource(R.string.verdict_split, dish?.name.orEmpty())
    Mood.CLOSE -> stringResource(R.string.verdict_close)
    Mood.SAME -> stringResource(R.string.verdict_same)
    Mood.UNKNOWN -> stringResource(R.string.verdict_unknown)
}

@Composable
private fun ScoreCard(title: String, detail: String?, scores: List<PersonScore>, words: List<String>, crew: Crew) {
    val (rated, missing) = scores.partition { it.score != null }
    val lines = rated.map { stringResource(R.string.ratings_line, it.name, it.score ?: 0) }
    RatingCard(Modifier.semantics(mergeDescendants = true) { }) {
        Column {
            Text(title, color = ColorPair.FIELD.foreground, style = BeefText.cardTitle)
            detail?.let { Text(it, color = ColorPair.SECONDARY_FIELD.foreground) }
        }
        if (rated.isNotEmpty()) {
            ScoreLine(rated, words, crew)
            Text(lines.joinToString(), color = ColorPair.SECONDARY_FIELD.foreground, style = BeefText.small)
        }
        if (missing.isNotEmpty()) {
            val names = missing.joinToString { it.name }
            Text(stringResource(R.string.ratings_missing, names), color = ColorPair.SECONDARY_FIELD.foreground)
        }
    }
}

@Composable
private fun RatingCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier
        .fillMaxWidth()
        .background(ColorPair.FIELD.background, RoundedCornerShape(24.dp))
        .padding(horizontal = 18.dp, vertical = 16.dp),
    content = content
)

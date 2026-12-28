package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.PersonScore
import mg.beef.app.feature.meal.domain.comments
import mg.beef.app.feature.meal.domain.scoresByCriterion
import mg.beef.app.feature.meal.domain.scoresByDish
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.MemberFaces

/** Les notes de tous, plat par plat puis critère par critère, pour comparer d'un coup d'œil. */
@Composable
fun RevealedRatings(meal: Meal, crew: Crew, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        RatingsPart(R.string.ratings_title) {
            meal.scoresByDish().forEach { ScoresRow(it.dish.name, it.scores, crew) }
            meal.people.filter { it.dishes.isEmpty() }.forEach { person ->
                NamedRow(person.name, { SmallFace(person.id, person.name, crew) }) { EmptyShare() }
            }
        }
        RatingsPart(R.string.rating_meal_title) {
            meal.scoresByCriterion().forEach { ScoresRow(stringResource(it.criterion.label), it.scores, crew) }
        }
        val comments = meal.comments()
        if (comments.isEmpty()) return@Column
        RatingsPart(R.string.ratings_comments_title) {
            comments.forEach { comment ->
                NamedRow(comment.name, { SmallFace(comment.userId, comment.name, crew) }) {
                    Text(stringResource(R.string.ratings_comment, comment.text))
                }
            }
        }
    }
}

@Composable
private fun EmptyShare() = Text(stringResource(R.string.share_empty), color = ColorPair.SECONDARY.foreground)

@Composable
private fun RatingsPart(title: Int, rows: @Composable () -> Unit) {
    Column {
        Text(stringResource(title), Modifier.semantics { heading() }, style = BeefText.cardTitle)
        rows()
    }
}

@Composable
private fun NamedRow(name: String, face: @Composable () -> Unit = { }, content: @Composable () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 10.dp)
            .semantics(mergeDescendants = true) { }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            face()
            Text(name, style = BeefText.label)
        }
        content()
    }
    RowDivider()
}

@Composable
private fun ScoresRow(name: String, scores: List<PersonScore>, crew: Crew) = NamedRow(name) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        scores.forEach { score ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                SmallFace(score.userId, score.name, crew)
                PersonScoreText(score)
            }
        }
    }
}

/** Le nom est écrit à côté : TalkBack ne le lit qu'une fois. */
@Composable
private fun SmallFace(userId: String, name: String, crew: Crew) =
    MemberFaces(listOf(CrewMember(userId, name)), crew, Modifier.clearAndSetSemantics { }, size = 28.dp)

/** Le nom reste discret ; la note, en gras, se compare. */
@Composable
private fun PersonScoreText(person: PersonScore) {
    val score = person.score?.toString() ?: stringResource(R.string.score_missing)
    val sentence = stringResource(R.string.ratings_line, person.name, score)
    val scoreStyle = if (person.score == null) BeefText.body else BeefText.rating
    val text = buildAnnotatedString {
        append(sentence)
        val style = scoreStyle.toSpanStyle().merge(SpanStyle(color = ColorPair.BODY.foreground))
        addStyle(style, sentence.length - score.length, sentence.length)
    }
    Text(text, color = ColorPair.SECONDARY.foreground)
}

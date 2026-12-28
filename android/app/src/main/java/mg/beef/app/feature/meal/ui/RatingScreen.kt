package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import kotlinx.serialization.json.Json
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.Segments
import mg.beef.app.feature.meal.domain.MAX_COMMENT
import mg.beef.app.feature.meal.domain.MAX_SCORE
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.RatingDraft
import mg.beef.app.feature.meal.domain.criteria

private const val COMMENT_LINES = 3
private val DraftSaver = Saver<RatingDraft, String>(
    save = { Json.encodeToString(it) },
    restore = { Json.decodeFromString<RatingDraft>(it) }
)

/** [start] est la note déjà commencée ou enregistrée, et [onKeep] reçoit chaque changement. */
class RatingEntry(val start: RatingDraft, val onKeep: (RatingDraft) -> Unit, val onSave: (RatingDraft) -> Unit)

/** Ma note : le goût de chaque plat que j'ai mangé, puis le reste pour le repas entier. */
@Composable
fun RatingScreen(meal: Meal, entry: RatingEntry, onClose: () -> Unit) {
    var draft by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf(entry.start) }
    var isMissingShown by rememberSaveable { mutableStateOf(false) }
    val comment = rememberTextFieldState(draft.comment)
    val change = { changed: RatingDraft ->
        draft = changed
        entry.onKeep(changed)
    }
    val currentChange by rememberUpdatedState { text: String -> change(draft.copy(comment = text)) }
    LaunchedEffect(comment) {
        snapshotFlow { comment.text.toString() }.drop(1).collect { currentChange(it) }
    }
    val save = {
        isMissingShown = true
        if (draft.isComplete(meal)) entry.onSave(draft.copy(comment = comment.text.toString()))
    }
    PageFrame(
        title = stringResource(R.string.rating_title),
        onClose = onClose,
        action = {
            val isMissing = isMissingShown && !draft.isComplete(meal)
            if (isMissing) ErrorMessage(stringResource(R.string.error_rating_incomplete))
            BeefButton(stringResource(R.string.rating_save), save)
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            Text(stringResource(R.string.rating_reason), color = ColorPair.SECONDARY.foreground)
            RatingChoices(meal, draft, onChange = change)
            CommentField(comment)
        }
    }
}

@Composable
private fun RatingChoices(meal: Meal, draft: RatingDraft, onChange: (RatingDraft) -> Unit) {
    Text(stringResource(R.string.rating_taste_title), style = BeefText.cardTitle)
    meal.myDishes.forEach { dish ->
        ScoreChoice(dish.name, draft.tastes[dish.id]) { score ->
            onChange(draft.copy(tastes = draft.tastes + (dish.id to score)))
        }
    }
    Text(stringResource(R.string.rating_meal_title), style = BeefText.cardTitle)
    meal.mode.criteria.forEach { criterion ->
        ScoreChoice(stringResource(criterion.label), draft.scores[criterion]) { score ->
            onChange(draft.copy(scores = draft.scores + (criterion to score)))
        }
    }
}

@Composable
private fun CommentField(comment: TextFieldState) {
    BeefField(
        state = comment,
        label = stringResource(R.string.rating_comment_label),
        maxLength = MAX_COMMENT,
        onSubmit = { },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        lines = TextFieldLineLimits.MultiLine(minHeightInLines = COMMENT_LINES)
    )
}

@Composable
private fun ScoreChoice(label: String, score: Int?, onSelect: (Int) -> Unit) {
    val descriptions = (1..MAX_SCORE).map { stringResource(R.string.score_description, label, it) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = BeefText.label)
        Segments(
            labels = (1..MAX_SCORE).map(Int::toString),
            selected = score?.minus(1),
            onSelect = { onSelect(it + 1) },
            describe = descriptions::get
        )
    }
}

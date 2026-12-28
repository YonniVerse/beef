package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.Segments
import mg.beef.app.core.ui.SegmentsShape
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
    // Les lignes restent marquées jusqu'à leur note ; le message part dès qu'on corrige.
    var isMarked by rememberSaveable { mutableStateOf(false) }
    var isRefused by rememberSaveable { mutableStateOf(false) }
    val firstMissing = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val comment = rememberTextFieldState(draft.comment)
    val change = { changed: RatingDraft ->
        draft = changed
        isRefused = false
        entry.onKeep(changed)
    }
    val currentChange by rememberUpdatedState { text: String -> change(draft.copy(comment = text)) }
    LaunchedEffect(comment) {
        snapshotFlow { comment.text.toString() }.drop(1).collect { currentChange(it) }
    }
    val save: () -> Unit = {
        if (draft.isComplete(meal)) {
            entry.onSave(draft.copy(comment = comment.text.toString()))
        } else {
            isMarked = true
            isRefused = true
            scope.launch { firstMissing.bringIntoView() }
        }
    }
    PageFrame(
        title = stringResource(R.string.rating_title),
        onClose = onClose,
        action = {
            if (isRefused) ErrorMessage(stringResource(R.string.error_rating_incomplete))
            BeefButton(stringResource(R.string.rating_save), save)
        }
    ) {
        RatingLines {
            RatingChoices(meal, draft, firstMissing.takeIf { isMarked }, onChange = change)
            CommentField(comment)
        }
    }
}

@Composable
private fun RatingLines(content: @Composable () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Text(stringResource(R.string.rating_reason), color = ColorPair.SECONDARY.foreground)
        content()
    }
}

/** [firstMissing] suit la première ligne sans note, et les fait toutes marquer. Nul : rien n'a encore été refusé. */
@Composable
private fun RatingChoices(
    meal: Meal,
    draft: RatingDraft,
    firstMissing: BringIntoViewRequester?,
    onChange: (RatingDraft) -> Unit
) {
    val criteria = meal.mode.criteria
    val missingIndex = (meal.myDishes.map { draft.tastes[it.id] } + criteria.map { draft.scores[it] }).indexOf(null)
    val markOf = { index: Int -> firstMissing?.let { MissingMark(it.takeIf { index == missingIndex }) } }
    Text(stringResource(R.string.rating_taste_title), style = BeefText.cardTitle)
    meal.myDishes.forEachIndexed { index, dish ->
        ScoreChoice(dish.name, scoreWords(), draft.tastes[dish.id], markOf(index)) { score ->
            onChange(draft.copy(tastes = draft.tastes + (dish.id to score)))
        }
    }
    Text(stringResource(R.string.rating_meal_title), style = BeefText.cardTitle)
    criteria.forEachIndexed { index, criterion ->
        val mark = markOf(meal.myDishes.size + index)
        ScoreChoice(stringResource(criterion.label), scoreWords(criterion), draft.scores[criterion], mark) { score ->
            onChange(draft.copy(scores = draft.scores + (criterion to score)))
        }
    }
}

/** Ligne à montrer comme oubliée. [place] sert à y ramener l'écran. */
private class MissingMark(val place: BringIntoViewRequester?)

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

/** Le mot de la note n'apparaît qu'une fois choisie, à droite du nom, ou dessous si le texte est grand. */
@Composable
private fun ScoreChoice(label: String, words: List<String>, score: Int?, mark: MissingMark?, onSelect: (Int) -> Unit) {
    val isMissing = score == null && mark != null
    val outline = Modifier.border(2.dp, ColorPair.BODY.foreground, SegmentsShape)
    val descriptions = words.mapIndexed { index, word ->
        stringResource(R.string.score_description, label, index + 1, word)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = mark?.place?.let { Modifier.bringIntoViewRequester(it) } ?: Modifier
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }
        ) {
            val name = if (isMissing) stringResource(R.string.rating_missing, label) else label
            Text(name, Modifier.padding(end = 12.dp), style = BeefText.label)
            score?.let { Text(words[it - 1]) }
        }
        Segments(
            labels = (1..MAX_SCORE).map(Int::toString),
            selected = score?.minus(1),
            onSelect = { onSelect(it + 1) },
            modifier = if (isMissing) outline else Modifier,
            describe = descriptions::get
        )
    }
}

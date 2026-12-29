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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.PageStep
import mg.beef.app.core.ui.Segments
import mg.beef.app.core.ui.SegmentsShape
import mg.beef.app.feature.meal.domain.Criterion
import mg.beef.app.feature.meal.domain.MAX_COMMENT
import mg.beef.app.feature.meal.domain.MAX_SCORE
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.RatingDraft
import mg.beef.app.feature.meal.domain.criteria
import org.maplibre.android.style.expressions.Expression.get

private const val COMMENT_LINES = 3

/** Dernière page de la note : quantité, prix, accueil, et un mot si on veut. */
@Composable
fun MealRatingPage(
    meal: Meal,
    draft: RatingDraft,
    step: PageStep,
    onChange: (RatingDraft) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    // Les lignes restent marquées jusqu'à leur note ; le message part dès qu'on corrige.
    var isMarked by rememberSaveable { mutableStateOf(false) }
    var isRefused by rememberSaveable { mutableStateOf(false) }
    val firstMissing = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val change = { changed: RatingDraft ->
        isRefused = false
        onChange(changed)
    }
    val save: () -> Unit = {
        if (draft.isComplete(meal)) {
            onSave()
        } else {
            isMarked = true
            isRefused = true
            scope.launch { firstMissing.bringIntoView() }
        }
    }
    PageFrame(
        title = null,
        onClose = onBack,
        step = step,
        action = {
            if (isRefused) ErrorMessage(stringResource(R.string.error_rating_incomplete))
            BeefButton(stringResource(R.string.rating_save), save)
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            RatingTitle()
            CriterionChoices(meal.mode.criteria, draft, firstMissing.takeIf { isMarked }, change)
            CommentField(draft, change)
        }
    }
}

@Composable
private fun RatingTitle() = Text(
    text = stringResource(R.string.rating_meal_title),
    modifier = Modifier.semantics { heading() },
    style = BeefText.screenTitle
)

/** [firstMissing] suit la première ligne sans note, et les fait toutes marquer. Nul : rien n'a encore été refusé. */
@Composable
private fun CriterionChoices(
    criteria: List<Criterion>,
    draft: RatingDraft,
    firstMissing: BringIntoViewRequester?,
    onChange: (RatingDraft) -> Unit
) {
    val missingIndex = criteria.indexOfFirst { it !in draft.scores }
    criteria.forEachIndexed { index, criterion ->
        val mark = firstMissing?.let { MissingMark(it.takeIf { index == missingIndex }) }
        ScoreChoice(stringResource(criterion.label), scoreWords(criterion), draft.scores[criterion], mark) { score ->
            onChange(draft.copy(scores = draft.scores + (criterion to score)))
        }
    }
}

/** Ligne à montrer comme oubliée. [place] sert à y ramener l'écran. */
private class MissingMark(val place: BringIntoViewRequester?)

@Composable
private fun CommentField(draft: RatingDraft, onChange: (RatingDraft) -> Unit) {
    val comment = rememberTextFieldState(draft.comment)
    val currentChange by rememberUpdatedState { text: String -> onChange(draft.copy(comment = text)) }
    LaunchedEffect(comment) {
        snapshotFlow { comment.text.toString() }.drop(1).collect { currentChange(it) }
    }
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

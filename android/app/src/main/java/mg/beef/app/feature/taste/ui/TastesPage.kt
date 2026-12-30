package mg.beef.app.feature.taste.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.LinkRow
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily

/** Mes réponses, rangées par réponse. Toucher une ligne la change. [uiState] est nul tant qu'elles ne sont pas lues. */
@Composable
fun TastesPage(
    uiState: TastesUiState?,
    onAnswer: (TasteFamily, TasteAnswer?) -> Unit,
    onPlay: () -> Unit,
    onClose: () -> Unit
) {
    var changing by rememberSaveable { mutableStateOf<TasteFamily?>(null) }
    val answers = uiState?.answers
    PageFrame(title = null, onClose = onClose, action = {
        when {
            answers == null -> Unit
            answers.isEmpty() -> BeefButton(stringResource(R.string.game_start), onPlay)
            else -> BeefButton(stringResource(R.string.game_resume), onPlay, style = ButtonStyle.QUIET)
        }
    }) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.tastes_title),
                modifier = Modifier.semantics { heading() },
                style = BeefText.screenTitle
            )
            Text(stringResource(R.string.tastes_shared), color = ColorPair.SECONDARY.foreground)
            if (answers?.isEmpty() == true) {
                Text(stringResource(R.string.tastes_none), Modifier.padding(top = 20.dp), style = BeefText.action)
            }
            answers?.let { AnswerSections(it) { family -> changing = family } }
        }
    }
    changing?.let { family ->
        ChangeSheet(family, answers?.get(family), { onAnswer(family, it) }, onDone = { changing = null })
    }
}

@Composable
private fun AnswerSections(answers: Map<TasteFamily, TasteAnswer>, onChange: (TasteFamily) -> Unit) {
    TasteAnswer.entries.forEach { answer ->
        val families = TasteFamily.entries.filter { answers[it] == answer }
        if (families.isEmpty()) return@forEach
        Section(stringResource(answer.sectionTitle), topPadding = 18.dp) {
            families.forEachIndexed { index, family ->
                if (index > 0) RowDivider()
                LinkRow(family.shortName(), { onChange(family) }, value = stringResource(R.string.tastes_change))
            }
        }
    }
}

@Composable
private fun ChangeSheet(
    family: TasteFamily,
    answer: TasteAnswer?,
    onAnswer: (TasteAnswer?) -> Unit,
    onDone: () -> Unit
) {
    var isClosing by remember { mutableStateOf(false) }
    val change = { changed: TasteAnswer? ->
        onAnswer(changed)
        isClosing = true
    }
    BottomSheet(onDone, isClosing) {
        Text(family.shortName(), Modifier.semantics { heading() }, style = BeefText.sheetTitle)
        TasteAnswers(answer, change)
        TextLink(
            text = stringResource(R.string.tastes_remove),
            onClick = { change(null) },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

private val TasteAnswer.sectionTitle: Int
    get() = when (this) {
        TasteAnswer.LOVE -> R.string.tastes_loved
        TasteAnswer.MEH -> R.string.taste_answer_meh
        TasteAnswer.NEVER -> R.string.tastes_never
    }

/** Sans son article : « Fromage ». */
@Composable
private fun TasteFamily.shortName(): String =
    stringResource(label).substringAfter(' ').replaceFirstChar(Char::uppercase)

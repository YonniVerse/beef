package mg.beef.app.feature.taste.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.PageStep
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.core.ui.TextLink
import mg.beef.app.core.ui.pressable
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily

private val Questions = TasteFamily.entries

/** Un aliment à la fois. Chaque réponse part par [onAnswer] : la croix ne fait rien perdre. */
@Composable
fun TasteGamePage(uiState: TastesUiState?, onAnswer: (TasteFamily, TasteAnswer) -> Unit, onClose: () -> Unit) {
    if (uiState == null) return PageFrame(title = null, onClose = onClose) { }
    var index by rememberSaveable { mutableIntStateOf(uiState.firstQuestion()) }
    val family = Questions[index]
    val goOn = { if (index < Questions.lastIndex) index += 1 else onClose() }
    val goBack = { index = (index - 1).coerceAtLeast(0) }
    BackHandler(enabled = index > 0, onBack = goBack)
    PageFrame(
        title = null,
        onClose = onClose,
        step = PageStep(index + 1, Questions.size, canStop = true),
        trailing = { SkipButton(goOn) },
        action = {
            PreviousLink(isShown = index > 0, goBack, Modifier.align(Alignment.CenterHorizontally))
            TasteAnswers(uiState.answers[family], { answer ->
                onAnswer(family, answer)
                goOn()
            })
        }
    ) {
        // La photo suivante se charge pendant qu'on lit celle-ci.
        rememberPhoto(Questions.getOrNull(index + 1)?.let { uiState.photos[it] }, PhotoSize.MEDIUM)
        AnimatedContent(
            targetState = family,
            transitionSpec = { fadeIn(BeefMotion.fade()) togetherWith fadeOut(BeefMotion.quick()) },
            label = "TasteQuestion"
        ) { shown -> TasteQuestion(shown, uiState.photos[shown]) }
    }
}

/** Le premier aliment sans réponse ; tout est déjà répondu, on relit depuis le début. */
private fun TastesUiState.firstQuestion(): Int = Questions.indexOfFirst { it !in answers }.coerceAtLeast(0)

@Composable
private fun SkipButton(onSkip: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.pressable(onSkip).heightIn(min = 48.dp).padding(horizontal = 4.dp)
    ) { Text(stringResource(R.string.game_skip), style = BeefText.label) }
}

/** Garde sa place à la première question : les réponses ne bougent pas sous le doigt. */
@Composable
private fun PreviousLink(isShown: Boolean, onBack: () -> Unit, modifier: Modifier) {
    val hidden = if (isShown) Modifier else Modifier.alpha(0f).clearAndSetSemantics { }
    TextLink(stringResource(R.string.game_previous), onBack, modifier.then(hidden), isEnabled = isShown)
}

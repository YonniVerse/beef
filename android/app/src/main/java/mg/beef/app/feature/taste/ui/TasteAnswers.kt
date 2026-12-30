package mg.beef.app.feature.taste.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.focusRing
import mg.beef.app.core.ui.isWideWindow
import mg.beef.app.core.ui.pressableScale
import mg.beef.app.core.ui.tick
import mg.beef.app.feature.taste.domain.TasteAnswer

private val AnswerShape = RoundedCornerShape(29.dp)

@get:StringRes
val TasteAnswer.label: Int
    get() = when (this) {
        TasteAnswer.LOVE -> R.string.taste_answer_love
        TasteAnswer.MEH -> R.string.taste_answer_meh
        TasteAnswer.NEVER -> R.string.taste_answer_never
    }

/** Les trois réponses, empilées ; côte à côte sur un téléphone couché. */
@Composable
fun TasteAnswers(selected: TasteAnswer?, onSelect: (TasteAnswer) -> Unit, modifier: Modifier = Modifier) {
    if (isWideWindow()) {
        Row(modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(10.dp)) {
            TasteAnswer.entries.forEach { AnswerButton(it, it == selected, onSelect, Modifier.weight(1f)) }
        }
    } else {
        Column(modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(10.dp)) {
            TasteAnswer.entries.forEach { AnswerButton(it, it == selected, onSelect) }
        }
    }
}

@Composable
private fun AnswerButton(
    answer: TasteAnswer,
    isSelected: Boolean,
    onSelect: (TasteAnswer) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactions = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val colors = if (isSelected) ColorPair.SELECTED else ColorPair.FIELD
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .pressableScale(interactions)
            .background(colors.background, AnswerShape)
            .focusRing(interactions, colors.foreground, AnswerShape)
            .selectable(isSelected, interactions, indication = null, role = Role.RadioButton) {
                haptics.tick()
                onSelect(answer)
            }
            .heightIn(min = 58.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = stringResource(answer.label),
            // La même marge des deux côtés : la coche ne décale pas le texte.
            modifier = Modifier.padding(horizontal = 32.dp),
            color = colors.foreground,
            style = BeefText.action,
            textAlign = TextAlign.Center
        )
        if (isSelected) {
            Icon(painterResource(R.drawable.ic_check), null, Modifier.align(Alignment.CenterEnd), colors.foreground)
        }
    }
}

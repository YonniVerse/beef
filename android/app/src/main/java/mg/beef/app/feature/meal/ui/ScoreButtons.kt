package mg.beef.app.feature.meal.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.focusRing
import mg.beef.app.core.ui.pressableScale
import mg.beef.app.core.ui.tick

/** Au repos, un bouton laisse la place de grossir à celui qu'on choisit. */
private const val REST_SCALE = 0.84f

/** De 1 à 5, en ronds. Le bouton choisi grossit. TalkBack lit le plat, la note et son mot. */
@Composable
fun ScoreButtons(label: String, words: List<String>, score: Int?, onSelect: (Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().widthIn(max = 420.dp).selectableGroup(), Arrangement.spacedBy(4.dp)) {
        words.forEachIndexed { index, word ->
            val spoken = stringResource(R.string.score_description, label, index + 1, word)
            ScoreButton(index + 1, index + 1 == score, spoken, Modifier.weight(1f)) {
                haptics.tick()
                onSelect(index + 1)
            }
        }
    }
}

@Composable
private fun ScoreButton(score: Int, isSelected: Boolean, spoken: String, modifier: Modifier, onSelect: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val size = animateFloatAsState(
        targetValue = if (isSelected) 1f else REST_SCALE,
        animationSpec = if (BeefMotion.isAllowed()) BeefMotion.release() else snap()
    )
    val colors = if (isSelected) ColorPair.SELECTED else ColorPair.FIELD
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = size.value
                scaleY = size.value
            }
            .pressableScale(interactions)
            .background(colors.background, CircleShape)
            .focusRing(interactions, colors.foreground, CircleShape)
            .selectable(isSelected, interactions, indication = null, role = Role.RadioButton, onClick = onSelect)
            .semantics { contentDescription = spoken }
    ) {
        Text(score.toString(), color = colors.foreground, style = BeefText.rating)
    }
}

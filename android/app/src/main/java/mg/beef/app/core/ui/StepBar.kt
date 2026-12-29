package mg.beef.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import mg.beef.app.R

/** Un trait par page, plein jusqu'à la page ouverte. */
@Composable
fun StepBar(step: PageStep, modifier: Modifier = Modifier) {
    val spoken = stringResource(R.string.step_position, step.number, step.count)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken }
    ) {
        repeat(step.count) { index ->
            val color = if (index < step.number) ColorPair.BODY.foreground else ColorPair.FIELD.background
            Box(Modifier.weight(1f).height(5.dp).background(color, CircleShape))
        }
    }
}

package mg.beef.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/** Choix qui passent à la ligne, sous leur libellé. */
@Composable
fun ChoiceRow(label: String, modifier: Modifier = Modifier, choices: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = BeefText.label)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { choices() }
    }
}

/** [modifier] porte l'appui et le rôle, dans la forme arrondie. */
@Composable
fun ChoiceChip(label: String, isSelected: Boolean, modifier: Modifier = Modifier) {
    val colors = if (isSelected) ColorPair.BUTTON else ColorPair.FIELD
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(colors.background)
            .then(modifier)
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Text(label, color = colors.foreground, style = BeefText.label)
    }
}

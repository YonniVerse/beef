package mg.beef.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.feature.meal.ui.label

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

/** [modifier] porte l'appui et le rôle, dans la forme arrondie. [rest] : ses couleurs quand il n'est pas choisi. */
@Composable
fun ChoiceChip(label: String, isSelected: Boolean, modifier: Modifier = Modifier, rest: ColorPair = ColorPair.FIELD) {
    val colors = if (isSelected) ColorPair.SELECTED else rest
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

/** Un choix par ligne, quand les textes sont trop longs pour tenir côte à côte. [preview] se montre avant le texte. */
@Composable
fun ChoiceLine(
    label: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit = {}
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .selectable(isSelected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp)
    ) {
        preview()
        Text(label, Modifier.weight(1f), style = if (isSelected) BeefText.label else BeefText.body)
        // L'état se lit avec le rôle : la coche ne fait que le montrer.
        if (isSelected) Icon(painterResource(R.drawable.ic_check), null, tint = ColorPair.BODY.foreground)
    }
}

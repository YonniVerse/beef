package mg.beef.app.feature.addplace.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.ui.label

@Composable
fun TypeChoice(selected: PlaceType, onSelect: (PlaceType) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.place_type_label), style = BeefText.label)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.selectableGroup()
        ) {
            PlaceType.entries.forEach { type -> TypeButton(type, type == selected) { onSelect(type) } }
        }
    }
}

@Composable
private fun TypeButton(type: PlaceType, isSelected: Boolean, onClick: () -> Unit) {
    val colors = if (isSelected) ColorPair.BUTTON else ColorPair.FIELD
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(colors.background)
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Text(stringResource(type.label), color = colors.foreground, style = BeefText.label)
    }
}

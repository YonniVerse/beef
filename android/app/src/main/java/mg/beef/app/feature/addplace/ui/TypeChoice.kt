package mg.beef.app.feature.addplace.ui

import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import mg.beef.app.R
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.ChoiceRow
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.ui.label

@Composable
fun TypeChoice(selected: PlaceType, onSelect: (PlaceType) -> Unit, modifier: Modifier = Modifier) {
    ChoiceRow(stringResource(R.string.place_type_label), modifier) {
        PlaceType.entries.forEach { type ->
            val isSelected = type == selected
            ChoiceChip(
                label = stringResource(type.label),
                isSelected = isSelected,
                modifier = Modifier.selectable(isSelected, role = Role.RadioButton) { onSelect(type) }
            )
        }
    }
}

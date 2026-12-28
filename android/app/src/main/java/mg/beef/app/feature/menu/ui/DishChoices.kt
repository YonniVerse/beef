package mg.beef.app.feature.menu.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.ChoiceRow
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.menu.domain.DishForm
import mg.beef.app.feature.menu.domain.DishTag

private const val PRICE_LENGTH = 12

@Composable
fun CategoryChoice(selected: DishCategory, onSelect: (DishCategory) -> Unit) {
    ChoiceRow(stringResource(R.string.dish_category_label)) {
        DishCategory.entries.forEach { category ->
            val isSelected = category == selected
            ChoiceChip(
                label = stringResource(category.label),
                isSelected = isSelected,
                modifier = Modifier.selectable(isSelected, role = Role.RadioButton) { onSelect(category) }
            )
        }
    }
}

@Composable
fun TagChoice(selected: Set<DishTag>, onChange: (Set<DishTag>) -> Unit) {
    ChoiceRow(stringResource(R.string.dish_tags_label)) {
        DishTag.entries.forEach { tag ->
            val isSelected = tag in selected
            ChoiceChip(
                label = stringResource(tag.label),
                isSelected = isSelected,
                modifier = Modifier.toggleable(isSelected, role = Role.Checkbox) {
                    onChange(if (isSelected) selected - tag else selected + tag)
                }
            )
        }
    }
}

/** Le nom d'une taille ne se demande qu'à partir de deux. */
@Composable
fun SizeFields(fields: DishFields) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        fields.sizes.forEach { size ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (fields.sizes.size > 1) {
                    TextLine(size.label, R.string.dish_size_label, DishForm.MAX_SIZE_LABEL, Modifier.weight(1f))
                }
                BeefField(
                    state = size.price,
                    label = stringResource(R.string.dish_price_label),
                    maxLength = PRICE_LENGTH,
                    onSubmit = { },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (fields.sizes.size < DishForm.MAX_SIZES) {
                BeefButton(
                    text = stringResource(R.string.dish_size_add),
                    onClick = { fields.addSize() },
                    modifier = Modifier.weight(1f),
                    style = ButtonStyle.QUIET
                )
            }
            if (fields.sizes.size > 1) {
                BeefButton(
                    text = stringResource(R.string.dish_size_remove),
                    onClick = { fields.sizes.removeAt(fields.sizes.lastIndex) },
                    modifier = Modifier.weight(1f),
                    style = ButtonStyle.QUIET
                )
            }
        }
    }
}

package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.input.rememberTextFieldState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.CheckMark
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.ChoiceRow
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.meal.domain.DishChoice
import mg.beef.app.feature.meal.domain.toggle
import mg.beef.app.feature.meal.domain.withSize
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.MenuRow
import mg.beef.app.feature.menu.domain.toMenuRows
import mg.beef.app.feature.menu.ui.DishText
import mg.beef.app.feature.menu.ui.MenuSectionRow
import mg.beef.app.feature.menu.ui.text
import mg.beef.app.feature.place.ui.toggle

private const val SEARCH_LENGTH = 60

/** Carte du lieu, où l'on coche les plats d'une personne. [heading] défile avec elle. */
@Composable
fun DishPicker(
    menu: List<Dish>,
    chosen: List<DishChoice>,
    onChange: (List<DishChoice>) -> Unit,
    onAddDish: () -> Unit,
    heading: @Composable () -> Unit
) {
    var openSections by rememberSaveable { mutableStateOf(emptySet<String>()) }
    val search = rememberTextFieldState()
    val query = search.text.toString()
    val rows = remember(menu, query, openSections) { menu.toMenuRows(query, openSections) }
    LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
        item(key = "heading") { heading() }
        item(key = "search") {
            val label = stringResource(R.string.menu_search_label)
            BeefField(search, label, SEARCH_LENGTH, onSubmit = { }, isSearch = true)
        }
        items(rows, key = { it.key }, contentType = { it::class }) { row ->
            when (row) {
                is MenuRow.Section -> MenuSectionRow(row, ColorPair.BODY.foreground, onToggle = {
                    openSections = openSections.toggle(row.name.orEmpty())
                })

                is MenuRow.Item -> ChosenDishRow(
                    dish = row.dish,
                    choice = chosen.find { it.dishId == row.dish.id },
                    onToggle = { onChange(chosen.toggle(DishChoice(row.dish.id, row.dish.sizes.first().label))) },
                    onSize = { label -> onChange(chosen.withSize(row.dish.id, label)) }
                )
            }
        }
        if (rows.isEmpty() && query.isNotBlank()) {
            item(key = "none") { Text(stringResource(R.string.menu_search_empty)) }
        }
        item(key = "add") { AddDishButton(onAddDish) }
    }
}

@Composable
private fun AddDishButton(onAddDish: () -> Unit) {
    BeefButton(
        text = stringResource(R.string.dish_add_title),
        onClick = onAddDish,
        modifier = Modifier.padding(top = 16.dp),
        style = ButtonStyle.QUIET
    )
}

@Composable
private fun ChosenDishRow(dish: Dish, choice: DishChoice?, onToggle: () -> Unit, onSize: (String?) -> Unit) {
    val isChosen = choice != null
    Column {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(isChosen, role = Role.Checkbox) { onToggle() }
                .heightIn(min = 60.dp)
                .padding(vertical = 8.dp)
        ) {
            DishText(dish, ColorPair.BODY.foreground, ColorPair.SECONDARY.foreground, Modifier.weight(1f))
            CheckMark(isChosen)
        }
        if (choice != null && dish.hasSizes) {
            ChoiceRow(stringResource(R.string.record_size), Modifier.padding(bottom = 12.dp)) {
                dish.sizes.forEach { size ->
                    val isSelected = size.label == choice.sizeLabel
                    ChoiceChip(
                        label = size.text(),
                        isSelected = isSelected,
                        modifier = Modifier.selectable(isSelected, role = Role.RadioButton) { onSize(size.label) }
                    )
                }
            }
        }
    }
}

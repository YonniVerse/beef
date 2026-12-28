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
import mg.beef.app.feature.meal.domain.DraftDish
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.MenuRow
import mg.beef.app.feature.menu.domain.toMenuRows
import mg.beef.app.feature.menu.ui.DishText
import mg.beef.app.feature.menu.ui.MenuSectionRow
import mg.beef.app.feature.menu.ui.text
import mg.beef.app.feature.place.ui.toggle
import mg.beef.app.feature.session.domain.Crew

private const val SEARCH_LENGTH = 60

/** On choisit une personne, puis on coche ce qu'elle a mangé dans la carte du lieu. */
@Composable
fun DishesStep(
    draft: MealDraft,
    menu: List<Dish>,
    crew: Crew,
    onChange: ((MealDraft) -> MealDraft) -> Unit,
    onAddDish: () -> Unit
) {
    var eaterId by rememberSaveable { mutableStateOf(draft.authorId) }
    var openSections by rememberSaveable { mutableStateOf(emptySet<String>()) }
    val search = rememberTextFieldState()
    val query = search.text.toString()
    val rows = remember(menu, query, openSections) { menu.toMenuRows(query, openSections) }
    val chosen = remember(draft.dishes) { draft.dishes.associateBy { it.dishId } }
    Column {
        EaterChoice(draft, crew, eaterId, onSelect = { eaterId = it })
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
            item(key = "search") {
                BeefField(search, stringResource(R.string.menu_search_label), SEARCH_LENGTH, onSubmit = { })
            }
            items(rows, key = { it.key }, contentType = { it::class }) { row ->
                when (row) {
                    is MenuRow.Section -> MenuSectionRow(row, ColorPair.BODY.foreground, onToggle = {
                        openSections = openSections.toggle(row.name.orEmpty())
                    })

                    is MenuRow.Item -> EatenDishRow(
                        dish = row.dish,
                        eaten = chosen[row.dish.id],
                        eaterId = eaterId,
                        onToggle = {
                            onChange { it.toggleDish(row.dish.id, eaterId, row.dish.sizes.first().label) }
                        },
                        onSize = { label -> onChange { it.withSize(row.dish.id, label) } }
                    )
                }
            }
            if (rows.isEmpty() && query.isNotBlank()) {
                item(key = "none") { Text(stringResource(R.string.menu_search_empty)) }
            }
            item(key = "add") { AddDishButton(onAddDish) }
        }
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
private fun EaterChoice(draft: MealDraft, crew: Crew, selectedId: String, onSelect: (String) -> Unit) {
    ChoiceRow(stringResource(R.string.record_eater_label), Modifier.padding(horizontal = 20.dp)) {
        crew.members.filter { it.id in draft.participantIds }.forEach { member ->
            val isSelected = member.id == selectedId
            val count = draft.dishes.count { member.id in it.eaterIds }
            ChoiceChip(
                label = stringResource(R.string.record_eater, member.name, count),
                isSelected = isSelected,
                modifier = Modifier.selectable(isSelected, role = Role.RadioButton) { onSelect(member.id) }
            )
        }
    }
}

@Composable
private fun EatenDishRow(
    dish: Dish,
    eaten: DraftDish?,
    eaterId: String,
    onToggle: () -> Unit,
    onSize: (String?) -> Unit
) {
    val isEaten = eaten != null && eaterId in eaten.eaterIds
    Column {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(isEaten, role = Role.Checkbox) { onToggle() }
                .heightIn(min = 60.dp)
                .padding(vertical = 8.dp)
        ) {
            DishText(dish, ColorPair.BODY.foreground, ColorPair.SECONDARY.foreground, Modifier.weight(1f))
            CheckMark(isEaten)
        }
        if (eaten != null && isEaten && dish.hasSizes) {
            // Le serveur garde une taille par plat : le dire évite de croire à un choix par personne.
            val label = if (eaten.eaterIds.size > 1) R.string.record_size_shared else R.string.record_size
            ChoiceRow(stringResource(label), Modifier.padding(bottom = 12.dp)) {
                dish.sizes.forEach { size ->
                    val isSelected = size.label == eaten.sizeLabel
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

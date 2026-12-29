package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.CheckMark
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.ChoiceRow
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.SearchField
import mg.beef.app.feature.meal.domain.DishChoice
import mg.beef.app.feature.meal.domain.toggle
import mg.beef.app.feature.meal.domain.toggleCompanion
import mg.beef.app.feature.meal.domain.withSize
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.MenuRow
import mg.beef.app.feature.menu.domain.toChooseFrom
import mg.beef.app.feature.menu.domain.toMenuRows
import mg.beef.app.feature.menu.ui.DishText
import mg.beef.app.feature.menu.ui.MenuSectionRow
import mg.beef.app.feature.menu.ui.text
import mg.beef.app.feature.place.ui.namesTogether
import mg.beef.app.feature.place.ui.toggle
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.FaceChoice
import mg.beef.app.feature.session.ui.SmallFaceToggles

private val CardShape = RoundedCornerShape(24.dp)

/** Qui choisit, et tous ceux qui étaient là. */
class DishTable(val eaterId: String, val people: List<CrewMember>, val crew: Crew)

/** Carte du lieu, où l'on coche les plats d'une personne. [heading] défile avec elle. */
@Composable
fun DishPicker(
    menu: List<Dish>,
    chosen: List<DishChoice>,
    table: DishTable,
    onChange: (List<DishChoice>) -> Unit,
    onAddDish: () -> Unit,
    heading: (@Composable () -> Unit)? = null
) {
    var openSections by rememberSaveable { mutableStateOf(emptySet<String>()) }
    val search = rememberTextFieldState()
    val query = search.text.toString()
    // Le choix de départ, et non celui du moment : un plat qu'on décoche ne disparaît pas sous le doigt.
    val offered = remember(menu, table.eaterId) { menu.toChooseFrom(chosen.map { it.dishId }.toSet()) }
    val rows = remember(offered, query, openSections) { offered.toMenuRows(query, openSections) }
    Column {
        // Hors de la liste : on cherche un deuxième plat sans remonter toute la carte.
        val sides = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)
        SearchField(search, stringResource(R.string.menu_search_label), sides)
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)) {
            heading?.let { item(key = "heading") { it() } }
            items(rows, key = { it.key }, contentType = { it::class }) { row ->
                when (row) {
                    is MenuRow.Section -> MenuSectionRow(row, ColorPair.BODY.foreground, onToggle = {
                        openSections = openSections.toggle(row.name.orEmpty())
                    })

                    is MenuRow.Item -> ChosenDishRow(row.dish, chosen, table, onChange)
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

/** Coché, le plat devient une carte : sa taille, et les visages de ceux qui en ont mangé. */
@Composable
private fun ChosenDishRow(
    dish: Dish,
    chosen: List<DishChoice>,
    table: DishTable,
    onChange: (List<DishChoice>) -> Unit
) {
    val choice = chosen.find { it.dishId == dish.id }
    val toggle = { onChange(chosen.toggle(DishChoice(dish.id, dish.sizes.first().label))) }
    if (choice == null) {
        DishLine(dish, isChosen = false, onToggle = toggle)
        RowDivider()
        return
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(ColorPair.FIELD.background, CardShape)
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 16.dp)
    ) {
        DishLine(dish, isChosen = true, onToggle = toggle)
        if (dish.hasSizes) SizeChoice(dish, choice) { label -> onChange(chosen.withSize(dish.id, label)) }
        if (table.people.size > 1) {
            val eaters = FaceChoice(table.ordered(), (choice.sharedWith + table.eaterId).toSet(), table.eaterId)
            SmallFaceToggles(eaters, table.crew, table.sharingText(choice.sharedWith)) { id ->
                onChange(chosen.toggleCompanion(dish.id, id))
            }
        }
    }
}

@Composable
private fun DishLine(dish: Dish, isChosen: Boolean, onToggle: () -> Unit) {
    val quiet = if (isChosen) ColorPair.SECONDARY_FIELD else ColorPair.SECONDARY
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(isChosen, role = Role.Checkbox) { onToggle() }
            .heightIn(min = 60.dp)
            .padding(vertical = 8.dp)
    ) {
        DishText(dish, ColorPair.BODY.foreground, quiet.foreground, Modifier.weight(1f))
        CheckMark(isChosen)
    }
}

@Composable
private fun SizeChoice(dish: Dish, choice: DishChoice, onSize: (String?) -> Unit) {
    ChoiceRow(stringResource(R.string.record_size)) {
        dish.sizes.forEach { size ->
            val isSelected = size.label == choice.sizeLabel
            ChoiceChip(
                label = size.text(),
                isSelected = isSelected,
                modifier = Modifier.selectable(isSelected, role = Role.RadioButton) { onSize(size.label) },
                rest = ColorPair.BODY
            )
        }
    }
}

private fun DishTable.ordered(): List<CrewMember> = people.sortedByDescending { it.id == eaterId }

@Composable
private fun DishTable.sharingText(companionIds: List<String>): String {
    val names = people.filter { it.id in companionIds }
        .map { if (it.id == crew.selfId) stringResource(R.string.share_with_me) else it.name }
    return when (names.size) {
        0 -> stringResource(R.string.share_question)
        1 -> stringResource(R.string.share_with, names.single())
        else -> stringResource(R.string.share_with, namesTogether(names))
    }
}

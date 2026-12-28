package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.ChoiceRow
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.session.domain.Crew

/** Mes plats, si je les connais déjà. Ceux des autres se demandent : chacun remplit d'ordinaire les siens. */
@Composable
fun DishesStep(
    draft: MealDraft,
    menu: List<Dish>,
    crew: Crew,
    onChange: ((MealDraft) -> MealDraft) -> Unit,
    onAddDish: () -> Unit
) {
    var eaterId by rememberSaveable { mutableStateOf(draft.authorId) }
    var isHelping by rememberSaveable { mutableStateOf(draft.shares.any { (id, _) -> id != draft.authorId }) }
    DishPicker(
        menu = menu,
        chosen = draft.shareOf(eaterId),
        onChange = { dishes -> onChange { it.withShare(eaterId, dishes) } },
        onAddDish = onAddDish
    ) {
        Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.record_dishes_reason), color = ColorPair.SECONDARY.foreground)
            if (isHelping) {
                EaterChoice(draft, crew, eaterId, onSelect = { eaterId = it })
            } else {
                BeefButton(stringResource(R.string.record_help), { isHelping = true }, style = ButtonStyle.QUIET)
            }
        }
    }
}

@Composable
private fun EaterChoice(draft: MealDraft, crew: Crew, selectedId: String, onSelect: (String) -> Unit) {
    ChoiceRow(stringResource(R.string.record_eater_label)) {
        crew.members.filter { it.id in draft.participantIds }.forEach { member ->
            val isSelected = member.id == selectedId
            ChoiceChip(
                label = stringResource(R.string.record_eater, member.name, draft.shareOf(member.id).size),
                isSelected = isSelected,
                modifier = Modifier.selectable(isSelected, role = Role.RadioButton) { onSelect(member.id) }
            )
        }
    }
}

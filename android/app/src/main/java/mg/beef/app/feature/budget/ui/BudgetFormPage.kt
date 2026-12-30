package mg.beef.app.feature.budget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonState
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.Segments
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.feature.menu.ui.formatAmount
import mg.beef.app.feature.place.ui.toggle
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.FaceChoice
import mg.beef.app.feature.session.ui.FaceToggles

private val QuickAmounts = listOf(20_000L, 40_000L, START_AMOUNT)

/** La somme, comment on mange, et avec qui. */
@Composable
fun BudgetFormPage(
    viewModel: BudgetViewModel,
    uiState: BudgetUiState,
    crew: Crew,
    onClose: () -> Unit,
    onFind: () -> Unit
) {
    val ariary = viewModel.amount.ariary
    PageFrame(title = null, onClose = onClose, action = {
        BeefButton(
            text = stringResource(if (uiState.isSearching) R.string.budget_searching else R.string.budget_find),
            onClick = onFind,
            isEnabled = ariary > 0 && !uiState.isSearching,
            state = if (uiState.isSearching) ButtonState.WAITING else ButtonState.READY
        )
    }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            val title = stringResource(R.string.budget_title)
            Text(title, Modifier.semantics { heading() }, style = BeefText.screenTitle)
            AmountField(viewModel.amount, Modifier.padding(top = 18.dp))
            QuickAmountRow(ariary, viewModel::setAmount, Modifier.padding(top = 14.dp))
            BudgetChoices(uiState.form, viewModel::edit, Modifier.padding(top = 22.dp))
            Section(stringResource(R.string.budget_people)) {
                val people = FaceChoice(crew.members, uiState.form.companionIds + crew.selfId, crew.selfId)
                FaceToggles(people, crew, Modifier.padding(top = 8.dp, bottom = 12.dp)) { id ->
                    viewModel.edit { it.copy(companionIds = it.companionIds.toggle(id)) }
                }
            }
        }
    }
}

/** De même largeur, sauf en grand texte où un montant se couperait. */
@Composable
private fun QuickAmountRow(chosen: Long, onChoose: (Long) -> Unit, modifier: Modifier) {
    val gap = Arrangement.spacedBy(8.dp)
    if (isLargeText()) {
        FlowRow(modifier.fillMaxWidth().selectableGroup(), gap, gap) {
            QuickAmounts.forEach { QuickAmount(it, it == chosen, onChoose) }
        }
        return
    }
    Row(modifier.fillMaxWidth().selectableGroup(), gap) {
        QuickAmounts.forEach { amount ->
            Box(Modifier.weight(1f), propagateMinConstraints = true) {
                QuickAmount(amount, amount == chosen, onChoose)
            }
        }
    }
}

@Composable
private fun QuickAmount(amount: Long, isChosen: Boolean, onChoose: (Long) -> Unit) = ChoiceChip(
    label = formatAmount(amount),
    isSelected = isChosen,
    modifier = Modifier.selectable(isChosen, role = Role.RadioButton) { onChoose(amount) }
)

@Composable
private fun BudgetChoices(form: BudgetForm, onEdit: ((BudgetForm) -> BudgetForm) -> Unit, modifier: Modifier) {
    Column(modifier, Arrangement.spacedBy(10.dp)) {
        TwoWays(R.string.budget_for_all, R.string.budget_per_person, form.isPerPerson) { isPerPerson ->
            onEdit { it.copy(isPerPerson = isPerPerson) }
        }
        TwoWays(R.string.budget_own_dish, R.string.budget_shared, form.isShared) { isShared ->
            onEdit { it.copy(isShared = isShared) }
        }
    }
}

@Composable
private fun TwoWays(first: Int, second: Int, isSecond: Boolean, onChoose: (isSecond: Boolean) -> Unit) = Segments(
    labels = listOf(stringResource(first), stringResource(second)),
    selected = if (isSecond) 1 else 0,
    onSelect = { onChoose(it == 1) }
)

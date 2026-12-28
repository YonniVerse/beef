package mg.beef.app.feature.goal.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ProgressBar
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.Section
import mg.beef.app.feature.goal.domain.Goal
import mg.beef.app.feature.goal.domain.GoalPlan
import mg.beef.app.feature.place.domain.Place

/**
 * Les objectifs de la bande. Un appui sur l'un d'eux le change ou le retire.
 * [canAdd] est faux dans une bande trop petite.
 */
@Composable
fun GoalSection(
    uiState: GoalsUiState,
    places: List<Place>,
    actions: GoalActions,
    canAdd: Boolean,
    modifier: Modifier = Modifier
) {
    var isAdding by rememberSaveable { mutableStateOf(false) }
    var editedId by rememberSaveable { mutableStateOf<String?>(null) }
    Section(stringResource(R.string.goals_title), modifier) {
        if (uiState.goals.isEmpty()) {
            val text = if (canAdd) R.string.goals_empty else R.string.crew_too_small_goals
            Text(stringResource(text), color = ColorPair.SECONDARY.foreground)
        }
        uiState.goals.forEachIndexed { index, goal ->
            if (index > 0) RowDivider()
            GoalRow(goal, places, uiState.nextOutingAt, onOpen = { editedId = goal.id })
        }
        if (canAdd) BeefButton(stringResource(R.string.goal_choose), { isAdding = true }, Modifier.padding(top = 12.dp))
    }
    val edited = uiState.goals.find { it.id == editedId }
    if (!isAdding && edited == null) return
    val close = {
        isAdding = false
        editedId = null
    }
    GoalSheet(
        edited = edited,
        goals = uiState.goals,
        places = places,
        actions = GoalActions(
            onSave = { goal, plan ->
                close()
                actions.onSave(goal, plan)
            },
            onRemove = { goal ->
                close()
                actions.onRemove(goal)
            }
        ),
        onDismiss = close
    )
}

/** Le rouge reste réservé à ce qui a été goûté. */
@Composable
private fun GoalRow(goal: Goal, places: List<Place>, nextOutingAt: Long?, onOpen: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.goal_change_title), onClick = onOpen)
            .padding(vertical = 12.dp)
    ) {
        Text(goal.plan.title(places), style = BeefText.label)
        Text(goal.sentence(places, nextOutingAt), color = ColorPair.SECONDARY.foreground)
        val progress = goal.progress?.takeIf { !it.isAchieved } ?: return@Column
        val color = if (goal.plan is GoalPlan.Card) ColorPair.PROGRESS.foreground else ColorPair.BODY.foreground
        ProgressBar(progress.fraction, color, ColorPair.PROGRESS.background, Modifier.padding(top = 6.dp))
    }
}

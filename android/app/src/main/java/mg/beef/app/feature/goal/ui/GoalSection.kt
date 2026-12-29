package mg.beef.app.feature.goal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ProgressBar
import mg.beef.app.core.ui.Section
import mg.beef.app.feature.goal.domain.Goal
import mg.beef.app.feature.goal.domain.GoalPlan
import mg.beef.app.feature.place.domain.Place

private val GOAL_CARD_SHAPE = RoundedCornerShape(20.dp)
private val GOAL_BADGE_SIZE = 34.dp
private val GOAL_ICON_SIZE = 18.dp
private val DONE_ICON_SIZE = 14.dp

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
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (uiState.goals.isEmpty()) EmptyGoalCard(canAdd)
            uiState.goals.forEach { goal ->
                GoalCard(goal, places, uiState.nextOutingAt, onOpen = { editedId = goal.id })
            }
        }
        if (canAdd) {
            val style = if (uiState.goals.isEmpty()) ButtonStyle.MAIN else ButtonStyle.QUIET
            val buttonText = stringResource(R.string.goal_choose)
            BeefButton(buttonText, { isAdding = true }, Modifier.padding(top = 12.dp), style = style)
        }
    }
    val edited = uiState.goals.find { it.id == editedId }
    if (!isAdding && edited == null) return
    val close = {
        isAdding = false
        editedId = null
    }
    val wrapped = GoalActions(
        onSave = { goal, plan ->
            close()
            actions.onSave(goal, plan)
        },
        onRemove = { goal ->
            close()
            actions.onRemove(goal)
        }
    )
    GoalSheet(edited, uiState.goals, places, wrapped, onDismiss = close)
}

@Composable
private fun EmptyGoalCard(canAdd: Boolean) {
    val text = if (canAdd) R.string.goals_empty else R.string.crew_too_small_goals
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(ColorPair.FIELD.background, GOAL_CARD_SHAPE)
            .padding(16.dp)
    ) {
        Icon(
            painterResource(R.drawable.ic_target),
            contentDescription = null,
            tint = ColorPair.SECONDARY_FIELD.foreground,
            modifier = Modifier.size(GOAL_ICON_SIZE)
        )
        Text(stringResource(text), color = ColorPair.SECONDARY_FIELD.foreground)
    }
}

/** Le rouge reste réservé à ce qui a été goûté. */
@Composable
private fun GoalCard(goal: Goal, places: List<Place>, nextOutingAt: Long?, onOpen: () -> Unit) {
    val progress = goal.progress
    val isAchieved = progress?.isAchieved == true
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(GOAL_CARD_SHAPE)
            .background(ColorPair.FIELD.background)
            .clickable(onClickLabel = stringResource(R.string.goal_change_title), onClick = onOpen)
            .padding(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            GoalBadge(goal.plan, isAchieved)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(goal.plan.title(places), color = ColorPair.FIELD.foreground, style = BeefText.label)
                Text(
                    text = goal.sentence(places, nextOutingAt),
                    color = ColorPair.SECONDARY_FIELD.foreground,
                    style = BeefText.small
                )
            }
            if (isAchieved) {
                DonePill()
            } else if (progress != null && progress.total > 0) {
                Text(
                    text = "${progress.count}/${progress.total}",
                    color = ColorPair.FIELD.foreground,
                    style = BeefText.label.copy(fontFeatureSettings = "tnum")
                )
            }
        }
        val activeProgress = progress?.takeIf { !it.isAchieved } ?: return@Column
        val color = if (goal.plan is GoalPlan.Card) ColorPair.PROGRESS.foreground else ColorPair.BODY.foreground
        ProgressBar(activeProgress.fraction, color, ColorPair.PROGRESS.background)
    }
}

@Composable
private fun GoalBadge(plan: GoalPlan, isAchieved: Boolean) {
    val icon = when {
        isAchieved -> R.drawable.ic_check
        plan is GoalPlan.Card -> R.drawable.ic_dish
        else -> R.drawable.ic_target
    }
    val background = if (isAchieved) ColorPair.SELECTED.background else ColorPair.BODY.background
    val tint = if (isAchieved) ColorPair.SELECTED.foreground else ColorPair.BODY.foreground
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(GOAL_BADGE_SIZE).background(background, CircleShape)
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(GOAL_ICON_SIZE))
    }
}

@Composable
private fun DonePill() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(ColorPair.SELECTED.background, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Icon(
            painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = ColorPair.SELECTED.foreground,
            modifier = Modifier.size(DONE_ICON_SIZE)
        )
        Text(
            text = stringResource(R.string.goals_done_short),
            color = ColorPair.SELECTED.foreground,
            style = BeefText.badge
        )
    }
}

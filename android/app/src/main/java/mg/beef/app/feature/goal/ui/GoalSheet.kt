package mg.beef.app.feature.goal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.Segments
import mg.beef.app.core.ui.Stepper
import mg.beef.app.core.ui.SwitchRow
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.crew.ui.ConfirmDialog
import mg.beef.app.feature.crew.ui.DialogChoice
import mg.beef.app.feature.goal.domain.Goal
import mg.beef.app.feature.goal.domain.GoalPeriod
import mg.beef.app.feature.goal.domain.GoalPlan
import mg.beef.app.feature.goal.domain.GoalRules
import mg.beef.app.feature.goal.domain.problemOf
import mg.beef.app.feature.place.domain.Place

private val FirstPlan = GoalPlan.Outings(target = 1, GoalPeriod.YEAR, isWholeCrewRequired = true)

/** Les deux choix restent remplis quand on passe de l'un à l'autre. */
data class GoalForm(val isCard: Boolean, val outings: GoalPlan.Outings = FirstPlan, val placeId: String? = null) {
    /** Vide tant qu'aucun lieu n'est choisi. */
    val plan: GoalPlan? get() = if (isCard) placeId?.let(GoalPlan::Card) else outings

    companion object {
        fun of(plan: GoalPlan?): GoalForm = when (plan) {
            null -> GoalForm(isCard = false)
            is GoalPlan.Outings -> GoalForm(isCard = false, outings = plan)
            is GoalPlan.Card -> GoalForm(isCard = true, placeId = plan.placeId)
        }

        val Saver: Saver<GoalForm, Any> = listSaver(
            save = { form ->
                with(form.outings) { listOf(form.isCard, target, period.name, isWholeCrewRequired, form.placeId) }
            },
            restore = { kept ->
                val (target, period, isWhole) = kept.drop(1)
                val outings = GoalPlan.Outings(target as Int, GoalPeriod.valueOf(period as String), isWhole as Boolean)
                GoalForm(kept.first() as Boolean, outings, kept.last() as String?)
            }
        )
    }
}

/** Sans [edited], un nouvel objectif. Le type ne se change plus ensuite. */
@Composable
fun GoalSheet(edited: Goal?, goals: List<Goal>, places: List<Place>, actions: GoalActions, onDismiss: () -> Unit) =
    BottomSheet(onDismiss) { GoalFormContent(edited, goals, places, actions) }

@Composable
fun GoalFormContent(edited: Goal?, goals: List<Goal>, places: List<Place>, actions: GoalActions) {
    var form by rememberSaveable(stateSaver = GoalForm.Saver) { mutableStateOf(GoalForm.of(edited?.plan)) }
    val plan = form.plan
    val problem = plan?.let { goals.problemOf(it, edited?.id) }
    Text(
        text = plan?.title(places) ?: stringResource(R.string.goal_card_unknown),
        style = BeefText.sheetTitle,
        modifier = Modifier.semantics {
            heading()
            liveRegion = LiveRegionMode.Polite
        }
    )
    if (edited == null) {
        Segments(
            labels = listOf(stringResource(R.string.goal_kind_outings), stringResource(R.string.goal_kind_card)),
            selected = if (form.isCard) 1 else 0,
            onSelect = { form = form.copy(isCard = it == 1) }
        )
    }
    if (form.isCard) {
        GoalPlacePicker(places, form.placeId, onPick = { form = form.copy(placeId = it) })
    } else {
        OutingsFields(form.outings, onChange = { form = form.copy(outings = it) })
    }
    Text(stringResource(R.string.goal_reason), color = ColorPair.SECONDARY.foreground)
    problem?.let { ErrorMessage(stringResource(it.message)) }
    BeefButton(
        text = stringResource(if (edited == null) R.string.goal_choose_this else R.string.goal_save),
        onClick = { if (plan != null) actions.onSave(edited, plan) },
        isEnabled = plan != null && problem == null
    )
    edited?.let { RemoveGoal(onRemove = { actions.onRemove(it) }) }
}

@Composable
private fun OutingsFields(plan: GoalPlan.Outings, onChange: (GoalPlan.Outings) -> Unit) {
    val step = { by: Int -> onChange(plan.copy(target = (plan.target + by).coerceIn(GoalRules.TARGETS))) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Stepper(
            label = stringResource(R.string.goal_target),
            value = pluralStringResource(R.plurals.goal_times, plan.target, plan.target),
            onLess = { step(-1) },
            onMore = { step(1) }
        )
        Segments(
            labels = listOf(stringResource(R.string.goal_monthly), stringResource(R.string.goal_yearly)),
            selected = plan.period.ordinal,
            onSelect = { onChange(plan.copy(period = GoalPeriod.entries[it])) }
        )
        SwitchRow(
            label = stringResource(R.string.goal_whole),
            isOn = plan.isWholeCrewRequired,
            onChange = { onChange(plan.copy(isWholeCrewRequired = it)) },
            reason = stringResource(R.string.goal_whole_reason)
        )
    }
}

/** L'objectif disparaît pour toute la bande : on demande avant. */
@Composable
private fun RemoveGoal(onRemove: () -> Unit) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    TextLink(stringResource(R.string.goal_remove), { isAsking = true }, Modifier.padding(bottom = 4.dp))
    if (!isAsking) return
    ConfirmDialog(
        title = R.string.goal_remove_title,
        reason = R.string.goal_remove_reason,
        main = DialogChoice(R.string.goal_remove, onRemove),
        other = DialogChoice(R.string.goal_keep) { isAsking = false },
        onDismiss = { isAsking = false }
    )
}

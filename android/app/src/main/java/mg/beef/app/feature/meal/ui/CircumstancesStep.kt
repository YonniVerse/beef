package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.CheckMark
import mg.beef.app.core.ui.Segments
import mg.beef.app.core.ui.Stepper
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.MemberFaces

private const val MINUTES_PER_STEP = 15L

/** Noms des lieux choisis, `null` tant qu'ils ne le sont pas. */
class CircumstanceTexts(val placeName: String?, val spotName: String?)

@Composable
fun CircumstancesStep(
    draft: MealDraft,
    texts: CircumstanceTexts,
    crew: Crew,
    onChange: ((MealDraft) -> MealDraft) -> Unit,
    onPick: (Picking) -> Unit,
    onRestart: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        PickedValue(
            label = stringResource(R.string.record_place_label),
            value = texts.placeName,
            missing = stringResource(R.string.record_place_missing),
            onPick = { onPick(Picking.PLACE) }
        )
        Segments(
            labels = MealMode.entries.map { stringResource(it.label) },
            selected = draft.mode.ordinal,
            onSelect = { index -> onChange { it.copy(mode = MealMode.entries[index]) } }
        )
        MomentSteppers(draft.eatenAt.toLocalDateTime()) { moment -> onChange { it.copy(eatenAt = moment.toMillis()) } }
        People(draft, crew) { id -> onChange { it.togglePerson(id) } }
        if (draft.mode != MealMode.ON_SITE) {
            ExtrasFields(
                mode = draft.mode,
                extras = draft.extras,
                spotName = texts.spotName,
                onChange = { edit -> onChange { it.copy(extras = edit(it.extras)) } },
                onPickSpot = { onPick(Picking.SPOT) }
            )
        }
        if (draft.shares.isNotEmpty()) {
            BeefButton(stringResource(R.string.record_restart), onRestart, style = ButtonStyle.QUIET)
        }
    }
}

/** Valeur choisie dans une liste, et de quoi en changer. */
@Composable
fun PickedValue(label: String, value: String?, missing: String, onPick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = BeefText.label)
        BeefButton(
            text = value?.let { stringResource(R.string.record_change, it) } ?: missing,
            onClick = onPick,
            style = ButtonStyle.QUIET
        )
    }
}

@Composable
fun MomentSteppers(moment: LocalDateTime, onChange: (LocalDateTime) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Stepper(
            label = stringResource(R.string.record_day_label),
            value = moment.dayText(),
            onLess = { onChange(moment.minusDays(1)) },
            onMore = { onChange(moment.plusDays(1)) }
        )
        Stepper(
            label = stringResource(R.string.record_hour_label),
            value = moment.hourText(),
            onLess = { onChange(moment.minusMinutes(MINUTES_PER_STEP)) },
            onMore = { onChange(moment.plusMinutes(MINUTES_PER_STEP)) }
        )
    }
}

@Composable
private fun People(draft: MealDraft, crew: Crew, onToggle: (String) -> Unit) {
    Column {
        Text(stringResource(R.string.record_people_label), style = BeefText.label)
        crew.members.forEach { member ->
            val isPresent = member.id in draft.participantIds
            val isSelf = member.id == draft.authorId
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(isPresent, enabled = !isSelf, role = Role.Checkbox) { onToggle(member.id) }
                    .heightIn(min = 56.dp)
            ) {
                MemberFaces(listOf(member), crew)
                val name = if (isSelf) stringResource(R.string.member_self, member.name) else member.name
                Text(name, Modifier.weight(1f), style = BeefText.action)
                CheckMark(isPresent)
            }
        }
    }
}

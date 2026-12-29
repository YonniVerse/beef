package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.CheckMark
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.MomentFields
import mg.beef.app.core.ui.Segments
import mg.beef.app.core.ui.focusRing
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.MemberFaces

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
        MomentFields(
            moment = draft.eatenAt.toLocalDateTime(),
            dayLabel = stringResource(R.string.record_day_label),
            timeLabel = stringResource(R.string.record_hour_label),
            maxDate = LocalDate.now()
        ) { moment -> onChange { it.copy(eatenAt = moment.toMillis()) } }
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
        val shown = value ?: missing
        val accessible = pickDescription(label, shown, value)
        val interactions = remember { MutableInteractionSource() }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .pressable(onPick, interactions = interactions)
                .background(ColorPair.FIELD.background, RoundedCornerShape(29.dp))
                .focusRing(interactions, ColorPair.FIELD.foreground, RoundedCornerShape(29.dp))
                .heightIn(min = 58.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics {
                    contentDescription = accessible
                    role = Role.Button
                }
        ) {
            Text(
                shown,
                color = ColorPair.FIELD.foreground,
                style = BeefText.action,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                painterResource(if (value == null) R.drawable.ic_arrow_right else R.drawable.ic_edit),
                contentDescription = null,
                tint = ColorPair.FIELD.foreground
            )
        }
    }
}

@Composable
private fun pickDescription(label: String, shown: String, value: String?): String = if (value == null) {
    stringResource(R.string.record_choose_accessible, label)
} else {
    stringResource(R.string.record_change_accessible, label, shown)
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

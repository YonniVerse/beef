package mg.beef.app.feature.meal.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.map
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.MomentFields
import mg.beef.app.core.ui.Segments
import mg.beef.app.feature.crew.ui.SheetTitle
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealMode

private enum class PillSheet { MOMENT, MODE }

/** Le lieu, l'heure et le mode en trois pastilles : justes la plupart du temps, elles se corrigent dans un panneau. */
@Composable
fun CircumstancePills(
    draft: MealDraft,
    placeName: String?,
    onChange: ((MealDraft) -> MealDraft) -> Unit,
    onPickPlace: () -> Unit
) {
    var opened by rememberSaveable { mutableStateOf<PillSheet?>(null) }
    val place = stringResource(R.string.record_place_label)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (placeName == null) {
            Pill(stringResource(R.string.record_place_missing), null, onPickPlace)
        } else {
            val spoken = stringResource(R.string.record_change_accessible, place, placeName)
            Pill(stringResource(R.string.record_place_change), spoken, onPickPlace)
        }
        ValuePill(R.string.record_moment_label, draft.eatenAt.toLocalDateTime().pillText()) {
            opened = PillSheet.MOMENT
        }
        ValuePill(R.string.record_mode_label, stringResource(draft.mode.label)) { opened = PillSheet.MODE }
    }
    when (opened) {
        PillSheet.MOMENT -> MomentSheet(draft, onChange) { opened = null }
        PillSheet.MODE -> ModeSheet(draft, onChange) { opened = null }
        null -> Unit
    }
}

/** L'heure seule si c'est aujourd'hui. */
@Composable
private fun LocalDateTime.pillText(): String =
    if (toLocalDate() == LocalDate.now()) hourText() else stringResource(R.string.meal_moment, dayText(), hourText())

@Composable
private fun ValuePill(@StringRes label: Int, value: String, onClick: () -> Unit) =
    Pill(value, stringResource(R.string.record_change_accessible, stringResource(label), value), onClick)

@Composable
private fun Pill(text: String, spoken: String?, onClick: () -> Unit) = ChoiceChip(
    label = text,
    isSelected = false,
    modifier = Modifier.clickable(role = Role.Button, onClick = onClick)
        .semantics { spoken?.let { contentDescription = it } }
)

@Composable
private fun MomentSheet(draft: MealDraft, onChange: ((MealDraft) -> MealDraft) -> Unit, onDone: () -> Unit) =
    PillPanel(R.string.record_moment_title, onDone) {
        MomentFields(
            moment = draft.eatenAt.toLocalDateTime(),
            dayLabel = stringResource(R.string.record_day_label),
            timeLabel = stringResource(R.string.record_hour_label),
            maxDate = LocalDate.now()
        ) { moment -> onChange { it.copy(eatenAt = moment.toMillis()) } }
    }

@Composable
private fun ModeSheet(draft: MealDraft, onChange: ((MealDraft) -> MealDraft) -> Unit, onDone: () -> Unit) =
    PillPanel(R.string.record_mode_title, onDone) {
        Segments(
            labels = MealMode.entries.map { stringResource(it.label) },
            selected = draft.mode.ordinal,
            onSelect = { index -> onChange { it.copy(mode = MealMode.entries[index]) } }
        )
    }

@Composable
private fun PillPanel(@StringRes title: Int, onDone: () -> Unit, content: @Composable () -> Unit) {
    var isClosing by remember { mutableStateOf(false) }
    BottomSheet(onDone, isClosing) {
        SheetTitle(title)
        content()
        BeefButton(stringResource(R.string.record_pill_done), { isClosing = true })
    }
}

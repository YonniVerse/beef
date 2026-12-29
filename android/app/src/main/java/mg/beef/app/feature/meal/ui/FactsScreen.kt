package mg.beef.app.feature.meal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlinx.serialization.json.Json
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.MomentFields
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealFacts
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.place.domain.Spot

private val FactsSaver = Saver<MealFacts, String>(
    save = { Json.encodeToString(it) },
    restore = { Json.decodeFromString<MealFacts>(it) }
)

/** L'heure et les détails du repas, communs à toute la table. */
@Composable
fun FactsScreen(meal: Meal, spots: List<Spot>, onClose: () -> Unit, onSave: (MealFacts) -> Unit) {
    var facts by rememberSaveable(stateSaver = FactsSaver) { mutableStateOf(meal.facts) }
    var isPickingSpot by rememberSaveable { mutableStateOf(false) }
    var isTooLate by rememberSaveable { mutableStateOf(false) }
    if (isPickingSpot) {
        BackHandler { isPickingSpot = false }
        SpotPicker(spots, here = null, onClose = { isPickingSpot = false }) { id ->
            facts = facts.copy(extras = facts.extras.copy(spotId = id))
            isPickingSpot = false
        }
        return
    }
    val save = {
        isTooLate = facts.eatenAt > System.currentTimeMillis()
        if (!isTooLate) onSave(facts)
    }
    PageFrame(
        title = stringResource(R.string.facts_title),
        onClose = onClose,
        action = {
            if (isTooLate) ErrorMessage(stringResource(R.string.error_meal_future))
            BeefButton(stringResource(R.string.facts_save), save)
        }
    ) {
        FactsFields(meal.mode, facts, spots, onChange = { facts = it }, onPickSpot = { isPickingSpot = true })
    }
}

@Composable
private fun FactsFields(
    mode: MealMode,
    facts: MealFacts,
    spots: List<Spot>,
    onChange: (MealFacts) -> Unit,
    onPickSpot: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Text(stringResource(R.string.facts_reason), color = ColorPair.SECONDARY.foreground)
        MomentFields(
            moment = facts.eatenAt.toLocalDateTime(),
            dayLabel = stringResource(R.string.record_day_label),
            timeLabel = stringResource(R.string.record_hour_label),
            maxDate = LocalDate.now()
        ) { onChange(facts.copy(eatenAt = it.toMillis())) }
        if (mode != MealMode.ON_SITE) {
            ExtrasFields(
                mode = mode,
                extras = facts.extras,
                spotName = spots.find { it.id == facts.extras.spotId }?.name,
                onChange = { edit -> onChange(facts.copy(extras = edit(facts.extras))) },
                onPickSpot = onPickSpot
            )
        }
    }
}

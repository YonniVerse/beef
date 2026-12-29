package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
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
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.feature.meal.domain.DishChoice
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.canClearShare
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember

private val ChoicesSaver = Saver<List<DishChoice>, String>(
    save = { Json.encodeToString(it) },
    restore = { Json.decodeFromString<List<DishChoice>>(it) }
)

/** Les plats d'une personne : les miens, ou ceux d'un autre pour dépanner. Ses notes, elle seule les donne. */
@Composable
fun ShareScreen(
    meal: Meal,
    personId: String,
    menu: List<Dish>,
    crew: Crew,
    onClose: () -> Unit,
    onAddDish: () -> Unit,
    onSave: (List<DishChoice>) -> Unit
) {
    val person = meal.people.find { it.id == personId } ?: return
    val isSelf = personId == meal.selfId
    var chosen by rememberSaveable(personId, stateSaver = ChoicesSaver) { mutableStateOf(person.dishes.toChoices()) }
    var isMissingShown by rememberSaveable { mutableStateOf(false) }
    PageFrame(
        title = if (isSelf) {
            stringResource(
                R.string.share_title
            )
        } else {
            stringResource(R.string.share_title_for, person.name)
        },
        onClose = onClose,
        action = {
            if (isMissingShown && chosen.isEmpty()) ErrorMessage(stringResource(R.string.error_share_empty))
            BeefButton(stringResource(R.string.share_save), onClick = {
                isMissingShown = true
                if (chosen.isNotEmpty()) onSave(chosen)
            })
        }
    ) {
        val table = DishTable(personId, meal.people.map { CrewMember(it.id, it.name) }, crew)
        DishPicker(menu, chosen, table, onChange = { chosen = it }, onAddDish) {
            Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val reason = if (isSelf) R.string.share_reason else R.string.share_reason_for
                Text(stringResource(reason), color = ColorPair.SECONDARY.foreground)
                if (isSelf && meal.canClearShare) {
                    BeefButton(stringResource(R.string.share_clear), { onSave(emptyList()) }, style = ButtonStyle.QUIET)
                }
            }
        }
    }
}

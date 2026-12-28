package mg.beef.app.feature.goal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.domain.toSearchText
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.CheckMark
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.tone

private const val MAX_SHOWN = 6
private const val MAX_TYPED = 80

/** Les cartes déjà entamées d'abord ; la recherche mène aux autres. */
@Composable
fun GoalPlacePicker(places: List<Place>, selectedId: String?, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    val typed = rememberTextFieldState()
    val query = typed.text.toString()
    val shown = remember(places, query, selectedId) { places.goalCandidates(query, selectedId) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BeefField(typed, stringResource(R.string.goal_place), MAX_TYPED, onSubmit = { }, isSearch = true)
        Column(Modifier.selectableGroup().padding(top = 4.dp)) {
            shown.forEach { place -> GoalPlaceRow(place, place.id == selectedId) { onPick(place.id) } }
        }
        if (shown.isEmpty()) Text(stringResource(R.string.goal_no_place), color = ColorPair.SECONDARY.foreground)
    }
}

/** Sans recherche, seulement les cartes relevées. Une recherche montre aussi les autres lieux, pour dire pourquoi. */
fun List<Place>.goalCandidates(typed: String, selectedId: String?): List<Place> {
    val query = typed.toSearchText()
    return filter { !it.isHidden && if (query.isEmpty()) it.countedCount > 0 else query in it.name.toSearchText() }
        .sortedWith(
            compareByDescending<Place> { it.id == selectedId }.thenByDescending { it.tastedCount }.thenBy { it.name }
        )
        .take(MAX_SHOWN)
}

@Composable
private fun GoalPlaceRow(place: Place, isSelected: Boolean, onPick: () -> Unit) {
    val hasCard = place.countedCount > 0
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (isSelected) ColorPair.FIELD.background else ColorPair.BODY.background)
            .selectable(isSelected, enabled = hasCard, role = Role.RadioButton, onClick = onPick)
            .padding(9.dp)
    ) {
        PhotoOrInitial(
            path = place.photo,
            name = place.name,
            tone = place.tone,
            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)),
            size = PhotoSize.THUMBNAIL,
            initialStyle = BeefText.label
        )
        Column(Modifier.weight(1f)) {
            Text(place.name, color = ColorPair.FIELD.foreground, style = BeefText.label)
            val state = if (hasCard) {
                val tasted = place.tastedCount
                pluralStringResource(R.plurals.goal_place_count, tasted, tasted, place.countedCount)
            } else {
                stringResource(R.string.goal_place_no_card)
            }
            Text(state, color = if (isSelected) ColorPair.FIELD.foreground else ColorPair.SECONDARY.foreground)
        }
        CheckMark(isSelected)
    }
}

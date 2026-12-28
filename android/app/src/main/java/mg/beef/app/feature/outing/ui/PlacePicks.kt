package mg.beef.app.feature.outing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.feature.outing.domain.CalendarMeal
import mg.beef.app.feature.outing.domain.named
import mg.beef.app.feature.outing.domain.suggestedFor
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.tone

private const val SEARCH_LENGTH = 60

/** Sans vignette, le texte reste centré dans sa pastille. */
private val TextInset = 10.dp

/** Favoris et lieux récents d'abord ; la recherche n'apparaît que si le bon lieu n'y est pas. */
@Composable
fun PlacePicks(places: List<Place>, meals: List<CalendarMeal>, selectedId: String?, onSelect: (String?) -> Unit) {
    var isSearching by rememberSaveable { mutableStateOf(false) }
    val search = rememberTextFieldState()
    val typed = search.text.toString()
    // L'ordre ne bouge pas quand on choisit : un lieu ne doit pas sauter sous le doigt.
    val suggested = remember(places, meals) { places.suggestedFor(selectedId, meals) }
    val shown = remember(places, suggested, typed) { if (typed.isBlank()) suggested else places.named(typed) }
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(typed) {
        if (typed.isBlank()) return@LaunchedEffect
        // Le champ seul reste visible au-dessus du clavier : les lieux trouvés sont dessous, une fois mesurés.
        withFrameNanos { }
        view.bringIntoView()
    }
    Column(Modifier.bringIntoViewRequester(view), Arrangement.spacedBy(8.dp)) {
        val sides = Modifier.padding(horizontal = 20.dp)
        Text(stringResource(R.string.outing_place_label), sides, style = BeefText.label)
        if (isSearching) {
            val label = stringResource(R.string.outing_place_search)
            BeefField(search, label, SEARCH_LENGTH, { }, sides, isSearch = true)
        }
        PlaceChips(shown, selectedId, onSelect, onSearch = { isSearching = true }.takeUnless { isSearching })
        if (typed.isNotBlank() && shown.isEmpty()) {
            Text(stringResource(R.string.outing_place_none), sides, color = ColorPair.SECONDARY.foreground)
        }
    }
}

@Composable
private fun PlaceChips(places: List<Place>, selectedId: String?, onSelect: (String?) -> Unit, onSearch: (() -> Unit)?) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.selectableGroup()
    ) {
        item(key = "undecided") {
            PlaceChip(selectedId == null, { onSelect(null) }) {
                Text(stringResource(R.string.outing_place_to_decide), Modifier.padding(start = TextInset))
            }
        }
        items(places, key = { it.id }) { place ->
            PlaceChip(place.id == selectedId, { onSelect(place.id) }) {
                PhotoOrInitial(
                    path = place.photo,
                    name = place.name,
                    tone = place.tone,
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
                    size = PhotoSize.THUMBNAIL,
                    initialStyle = BeefText.label
                )
                Text(place.name)
            }
        }
        if (onSearch != null) {
            item(key = "search") {
                PlaceChip(isSelected = false, onSearch) {
                    Text(stringResource(R.string.outing_place_other), Modifier.padding(start = TextInset))
                }
            }
        }
    }
}

@Composable
private fun PlaceChip(isSelected: Boolean, onSelect: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val colors = if (isSelected) ColorPair.SELECTED else ColorPair.FIELD
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(PlanChipShape)
            .background(colors.background)
            .selectable(isSelected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 56.dp)
            .padding(start = 8.dp, end = 18.dp)
    ) {
        CompositionLocalProvider(
            LocalContentColor provides colors.foreground,
            LocalTextStyle provides BeefText.label
        ) { content() }
    }
}

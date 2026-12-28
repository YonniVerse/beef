package mg.beef.app.feature.choose.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.choose.domain.PlaceFilter
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.ui.label

private val ActionShape = RoundedCornerShape(26.dp)

/** Deux actions secondaires tiennent côte à côte, ce que le grand bouton ne permet pas. */
@Composable
fun QuietAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .pressable(onClick)
            .background(ColorPair.FIELD.background, ActionShape)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(text, color = ColorPair.FIELD.foreground, style = BeefText.label, textAlign = TextAlign.Center)
    }
}

/** Les filtres défilent sur une ligne : les résultats restent visibles au-dessus du clavier. */
@Composable
fun FilterChips(filter: PlaceFilter, onChange: (PlaceFilter) -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.horizontalScroll(rememberScrollState())
    ) {
        FilterChip(R.string.filter_favorites, filter.isFavorite) { onChange(filter.copy(isFavorite = it)) }
        FilterChip(R.string.filter_untested, filter.isUntested) { onChange(filter.copy(isUntested = it)) }
        FilterChip(R.string.filter_unfinished, filter.isUnfinished) { onChange(filter.copy(isUnfinished = it)) }
        PlaceType.entries.forEach { type ->
            FilterChip(type.label, type in filter.types) { isOn ->
                onChange(filter.copy(types = if (isOn) filter.types + type else filter.types - type))
            }
        }
    }
}

@Composable
private fun FilterChip(label: Int, isOn: Boolean, onChange: (Boolean) -> Unit) =
    ChoiceChip(stringResource(label), isOn, Modifier.toggleable(isOn, role = Role.Checkbox, onValueChange = onChange))

/** Rien ne correspond : on retire les filtres, ou on ajoute le lieu cherché. */
@Composable
fun NothingFound(typed: String, filter: PlaceFilter, onFilter: (PlaceFilter) -> Unit, onAddPlace: (String) -> Unit) {
    val sentence = when {
        typed.isEmpty() -> stringResource(R.string.search_none_filters)
        filter.isEmpty -> stringResource(R.string.search_none, typed)
        else -> stringResource(R.string.search_none_both, typed)
    }
    Column(Modifier.padding(top = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(sentence, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = BeefText.action)
        if (!filter.isEmpty) {
            BeefButton(stringResource(R.string.filter_clear), onClick = { onFilter(PlaceFilter()) })
        } else {
            Text(stringResource(R.string.search_add_reason), color = ColorPair.SECONDARY.foreground)
        }
        if (typed.isNotEmpty()) {
            val style = if (filter.isEmpty) ButtonStyle.MAIN else ButtonStyle.QUIET
            BeefButton(stringResource(R.string.add_place_named, typed), onClick = { onAddPlace(typed) }, style = style)
        }
    }
}

@Composable
fun placeCount(count: Int): String = pluralStringResource(R.plurals.place_count, count, count)

/** Choisir sans chercher : autour de soi, ou en laissant faire le hasard. */
@Composable
fun OtherWays(onAround: () -> Unit, onDraw: () -> Unit, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.padding(bottom = 12.dp)) {
        QuietAction(stringResource(R.string.around_title), onAround, Modifier.weight(1f))
        QuietAction(stringResource(R.string.draw_action), onDraw, Modifier.weight(1f))
    }
}

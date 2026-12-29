package mg.beef.app.feature.choose.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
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
import mg.beef.app.feature.choose.domain.PlaceSearch
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.ui.label

private val ActionShape = RoundedCornerShape(26.dp)
private val ACTION_ICON_SIZE = 18.dp

/** Deux actions secondaires tiennent côte à côte, ce que le grand bouton ne permet pas. */
@Composable
fun QuietAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .pressable(onClick)
            .background(ColorPair.FIELD.background, ActionShape)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon?.let {
                Icon(
                    painterResource(it),
                    contentDescription = null,
                    tint = ColorPair.FIELD.foreground,
                    modifier = Modifier.size(ACTION_ICON_SIZE)
                )
            }
            Text(text, color = ColorPair.FIELD.foreground, style = BeefText.label, textAlign = TextAlign.Center)
        }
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
fun placeCount(count: Int): String =
    if (count == 0) stringResource(R.string.place_none) else pluralStringResource(R.plurals.place_count, count, count)

/** Choisir sans chercher : autour de soi, ou en laissant faire le hasard. */
@Composable
fun OtherWays(onAround: () -> Unit, onDraw: () -> Unit, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.padding(bottom = 12.dp)) {
        QuietAction(stringResource(R.string.around_title), onAround, Modifier.weight(1f), icon = R.drawable.ic_locate)
        QuietAction(stringResource(R.string.draw_action), onDraw, Modifier.weight(1f), icon = R.drawable.ic_die)
    }
}

/** Du plus proche au plus loin quand la position est connue, sinon dans l'ordre reçu. */
@Composable
fun rememberSearch(places: List<Place>, here: GeoPoint?): PlaceSearch {
    val typeNames = PlaceType.entries.associateWith { stringResource(it.label) }
    val pizzeria = stringResource(R.string.type_pizzeria)
    return remember(places, here, typeNames, pizzeria) {
        val ordered = here?.let { center -> places.sortedBy { center.metersTo(it.position) } } ?: places
        PlaceSearch(ordered) { place ->
            listOfNotNull(typeNames[place.type], pizzeria.takeIf { place.servesPizza })
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) = Text(
    text = text,
    modifier = modifier.padding(top = 18.dp, bottom = 6.dp).semantics { heading() },
    style = BeefText.cardTitle
)

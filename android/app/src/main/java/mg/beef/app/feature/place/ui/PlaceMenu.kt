package mg.beef.app.feature.place.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.feature.menu.domain.MenuRow
import mg.beef.app.feature.menu.domain.toMenuRows
import mg.beef.app.feature.menu.ui.DishRow
import mg.beef.app.feature.menu.ui.MenuSectionRow
import mg.beef.app.feature.place.domain.Place

private const val SEARCH_LENGTH = 60

/** En dessous, la carte se lit d'un coup d'œil. */
private const val SEARCHABLE_COUNT = 10

/** La dernière ligne reste au-dessus des deux boutons fixes. */
private val FixedButtonHeight = 174.dp

/** Carte du lieu, une ligne par élément pour défiler sans saccade. [heading] vient avant, dans la même liste. */
@Composable
fun PlaceMenu(
    place: Place,
    tint: Color,
    list: LazyListState,
    actions: PlaceActions,
    modifier: Modifier = Modifier,
    heading: @Composable () -> Unit
) {
    val search = rememberTextFieldState()
    var openSections by rememberSaveable { mutableStateOf(emptySet<String>()) }
    val query = search.text.toString()
    val rows = remember(place.dishes, query, openSections) { place.dishes.toMenuRows(query, openSections) }
    val sides = WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
    val line = Modifier.background(tint).windowInsetsPadding(sides).padding(horizontal = 20.dp)
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + FixedButtonHeight
    LazyColumn(modifier, list, PaddingValues(bottom = bottom)) {
        item(key = "title", contentType = "title") { heading() }
        if (place.dishes.size > SEARCHABLE_COUNT) {
            item(key = "search", contentType = "search") {
                MenuSearch(search, line)
            }
        }
        items(rows, key = { it.key }, contentType = { it::class }) { row ->
            when (row) {
                is MenuRow.Item -> DishRow(row.dish, { actions.edits.onDish(row.dish) }, line)

                is MenuRow.Section -> MenuSectionRow(
                    section = row,
                    color = TintedPage.text,
                    onToggle = { openSections = openSections.toggle(row.name.orEmpty()) },
                    modifier = line
                )
            }
        }
        if (rows.isEmpty() && query.isNotBlank()) {
            item(key = "none") { Text(stringResource(R.string.menu_search_empty), line, color = TintedPage.text) }
        }
        item(key = "add", contentType = "add") {
            BeefButton(
                text = stringResource(R.string.dish_add_title),
                onClick = { actions.edits.onDish(null) },
                modifier = line.padding(top = 20.dp),
                style = ButtonStyle.QUIET_ON_TINT
            )
        }
    }
}

@Composable
private fun MenuSearch(search: TextFieldState, modifier: Modifier) {
    CompositionLocalProvider(LocalContentColor provides TintedPage.text) {
        BeefField(search, stringResource(R.string.menu_search_label), SEARCH_LENGTH, { }, modifier, isSearch = true)
    }
}

fun Set<String>.toggle(element: String): Set<String> = if (element in this) this - element else this + element

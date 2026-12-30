package mg.beef.app.feature.place.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.ui.prices
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.taste.domain.DishSuggestion
import mg.beef.app.feature.taste.ui.sentence

/** Des plats pour moi, et la personne à qui les raisons s'adressent. */
class ForYou(val dishes: List<DishSuggestion>, val crew: Crew)

@Composable
fun rememberForYou(place: Place, crew: Crew, viewModel: ForYouViewModel): ForYou {
    val dishes by remember(viewModel, place.dishes, crew.selfId) { viewModel.dishesFor(crew.selfId, place.dishes) }
        .collectAsStateWithLifecycle(emptyList())
    return ForYou(dishes, crew)
}

/** « Pour toi », en haut de la carte. Rien à dire, pas de titre. L'appui fait comme dans le reste de la carte. */
fun LazyListScope.forYouRows(forYou: ForYou, line: Modifier, onDish: (Dish) -> Unit) {
    if (forYou.dishes.isEmpty()) return
    item(key = "for you", contentType = "for you title") {
        Text(
            text = stringResource(R.string.for_you_title),
            modifier = line.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp).semantics { heading() },
            color = TintedPage.text,
            style = BeefText.cardTitle
        )
    }
    items(forYou.dishes, key = { "for you ${it.dish.id}" }, contentType = { "for you dish" }) { suggestion ->
        ForYouRow(suggestion, forYou.crew, line) { onDish(suggestion.dish) }
    }
}

@Composable
private fun ForYouRow(suggestion: DishSuggestion, crew: Crew, modifier: Modifier, onOpen: () -> Unit) {
    val doubt = stringResource(R.string.for_you_doubt).takeIf { suggestion.doubtIds.isNotEmpty() }
    val facts = listOfNotNull(suggestion.reason?.sentence(crew), doubt, suggestion.dish.prices())
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.dish_correct_title), onClick = onOpen)
            .drawBehind { drawLine(TintedPage.divider, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
            .heightIn(min = 64.dp)
            .padding(vertical = 11.dp)
    ) {
        Text(suggestion.dish.name, color = TintedPage.text, style = BeefText.action)
        Text(facts.filter { it.isNotEmpty() }.joinToString(" "), color = TintedPage.text)
    }
}

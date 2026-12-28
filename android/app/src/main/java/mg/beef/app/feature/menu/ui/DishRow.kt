package mg.beef.app.feature.menu.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.util.Locale
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.feature.menu.domain.Dish

/** Plat sur la page d'un lieu. L'appui ouvre sa correction. */
@Composable
fun DishRow(dish: Dish, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.dish_correct_title), onClick = onOpen)
            .drawBehind { drawLine(TintedPage.divider, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
            .heightIn(min = 64.dp)
            .padding(vertical = 11.dp)
    ) {
        DishText(dish, TintedPage.text, TintedPage.text, Modifier.weight(1f))
        DishState(dish)
    }
}

/** Nom, ingrédients, puis prix, étiquettes et remarque. */
@Composable
fun DishText(dish: Dish, color: Color, secondary: Color, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(dish.name, color = color, style = BeefText.action)
        if (dish.ingredients.isNotEmpty()) Text(dish.ingredients, color = secondary)
        val facts = dish.facts()
        if (facts.isNotEmpty()) Text(facts, color = secondary)
        dish.priceSentence()?.let { Text(it, color = secondary, style = BeefText.small) }
    }
}

/** Boissons et suppléments ne disent pas « à goûter » : ils ne comptent pas. */
@Composable
private fun DishState(dish: Dish) {
    val rating = dish.rating
    if (rating != null) {
        val written = "%.1f".format(Locale.FRENCH, rating)
        val spoken = stringResource(R.string.dish_rating_description, written)
        Text(
            text = written,
            color = TintedPage.text,
            style = BeefText.rating,
            modifier = Modifier.semantics { contentDescription = spoken }
        )
    } else if (dish.isTasted || dish.isCounted) {
        val state = if (dish.isTasted) R.string.dish_tasted else R.string.dish_to_taste
        Text(stringResource(state), color = TintedPage.text, style = BeefText.label)
    }
}

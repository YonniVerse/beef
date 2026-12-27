package mg.beef.app.feature.place.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.util.Locale
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.feature.place.domain.Dish

private val TileShape = RoundedCornerShape(18.dp)

@Composable
fun DishRow(dish: Dish, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { }
            .drawBehind { drawLine(TintedPage.divider, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
            .heightIn(min = 84.dp)
            .padding(vertical = 11.dp)
    ) {
        val tile = Modifier.size(62.dp).clip(TileShape)
        if (dish.photo != null) {
            PhotoOrInitial(dish.photo, dish.name, TintedPage.emptyTile, tile, PhotoSize.THUMBNAIL)
        } else {
            Box(tile.background(TintedPage.emptyTile))
        }
        Column(Modifier.weight(1f)) {
            Text(dish.name, color = TintedPage.text, style = BeefText.action)
            Text(dish.ingredients, color = TintedPage.text)
        }
        DishResult(dish)
    }
}

@Composable
private fun DishResult(dish: Dish) {
    val rating = dish.rating
    if (rating == null) {
        val state = if (dish.isTasted) R.string.dish_tasted else R.string.dish_to_taste
        Text(stringResource(state), color = TintedPage.text, style = BeefText.label)
    } else {
        val written = String.format(Locale.FRENCH, "%.1f", rating)
        val spoken = stringResource(R.string.dish_rating_description, written)
        Text(
            text = written,
            color = TintedPage.text,
            style = BeefText.rating,
            modifier = Modifier.semantics { contentDescription = spoken }
        )
    }
}

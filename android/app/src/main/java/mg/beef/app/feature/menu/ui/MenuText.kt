package mg.beef.app.feature.menu.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import mg.beef.app.R
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.menu.domain.DishSize
import mg.beef.app.feature.menu.domain.DishTag

private val PriceDay = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH)

/** Un seul pour toute la carte : en créer un par prix ralentissait le défilement. */
private val Amount = NumberFormat.getIntegerInstance(Locale.FRENCH)

fun formatAmount(amount: Long): String = Amount.format(amount)

fun formatScore(score: Double): String {
    val isWhole = score % 1.0 == 0.0
    return (if (isWhole) "%.0f" else "%.1f").format(Locale.FRENCH, score)
}

@Composable
fun ariary(amount: Long): String = stringResource(R.string.amount_ariary, formatAmount(amount))

/** « Petite, 5 000 Ar », ou ce qu'on en sait. Vide si on ne sait rien. */
@Composable
fun DishSize.text(): String = listOfNotNull(label, price?.let { ariary(it) }).joinToString()

/** Chaque taille et son prix. Vide si on ne sait rien. */
@Composable
fun Dish.prices(): String = sizes.map { it.text() }.filter { it.isNotEmpty() }.joinToString(" ; ")

/** Tailles et prix, puis étiquettes et remarque, sur une ligne de texte. */
@Composable
fun Dish.facts(): String {
    val tagTexts = tags.map { stringResource(it.label) }
    return (listOf(prices()) + tagTexts + note).filter { it.isNotEmpty() }.joinToString(". ")
}

/** « Prix changé le 3 décembre 2026 » : un prix ancien se vérifie avant de commander. */
@Composable
fun Dish.priceSentence(): String? = priceChangedAt?.let {
    val day = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(PriceDay)
    stringResource(R.string.dish_price_changed, day)
}

@get:StringRes
val DishCategory.label: Int
    get() = when (this) {
        DishCategory.STARTER -> R.string.category_starter
        DishCategory.PIZZA -> R.string.category_pizza
        DishCategory.MAIN -> R.string.category_main
        DishCategory.DESSERT -> R.string.category_dessert
        DishCategory.DRINK -> R.string.category_drink
        DishCategory.OTHER -> R.string.category_other
    }

@get:StringRes
val DishTag.label: Int
    get() = when (this) {
        DishTag.NO_PORK -> R.string.tag_no_pork
        DishTag.VEGETARIAN -> R.string.tag_vegetarian
    }

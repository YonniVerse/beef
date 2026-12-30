package mg.beef.app.feature.budget.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.feature.menu.ui.ariary
import mg.beef.app.feature.taste.domain.PlaceRequest
import mg.beef.app.feature.taste.domain.PlaceSuggestion
import mg.beef.app.feature.taste.domain.PlanTotal
import mg.beef.app.feature.taste.domain.SuggestedPlate
import mg.beef.app.feature.taste.domain.TasteFamily

/** Le premier nombre écrit en lettres est « deux ». */
private const val FIRST_WRITTEN = 2

/** « trois », ou le chiffre pour un grand groupe. */
@Composable
fun personCountText(count: Int): String =
    stringArrayResource(R.array.eater_counts).getOrNull(count - FIRST_WRITTEN) ?: count.toString()

/** « Moyenne, 27 000 Ar, à découvrir ». */
@Composable
fun SuggestedPlate.detail(): String = listOfNotNull(
    size.label,
    size.price?.let { ariary(it) } ?: stringResource(R.string.budget_price_unknown),
    stringResource(R.string.budget_new_dish).takeIf { newForIds.containsAll(personIds) }
).joinToString()

/** Ce que la carte ne dit pas, et que l'un de ceux qui en mangent évite. */
@Composable
fun SuggestedPlate.doubtSentence(): String? {
    val names = doubts.map { stringResource(it.doubtLabel) }
    if (names.isEmpty()) return null
    val list = if (names.size == 1) {
        names.single()
    } else {
        stringResource(R.string.budget_or, names.dropLast(1).joinToString(), names.last())
    }
    return stringResource(R.string.budget_doubt, list)
}

/** Un total où un prix manque est un « au moins », jamais une promesse. */
@Composable
fun PlaceSuggestion.totalSentence(): String {
    val missing = plates.count { it.size.price == null }
    return when (missing) {
        0 -> ariary(total.ariary)
        plates.size -> stringResource(R.string.budget_no_price)
        1 -> stringResource(R.string.budget_at_least_one, ariary(total.ariary))
        else -> pluralStringResource(R.plurals.budget_at_least, missing, missing, ariary(total.ariary))
    }
}

@Composable
fun PlaceRequest.leftSentence(total: PlanTotal): String? {
    val left = (budget?.totalFor(personIds.size) ?: 0) - total.ariary
    if (!total.isExact || left <= 0) return null
    return stringResource(if (personIds.size == 1) R.string.budget_left_alone else R.string.budget_left, ariary(left))
}

/** Avec son article partitif : « s'il y a du porc ». */
@get:StringRes
private val TasteFamily.doubtLabel: Int
    get() = when (this) {
        TasteFamily.CHEESE -> R.string.doubt_cheese
        TasteFamily.PORK -> R.string.doubt_pork
        TasteFamily.BEEF -> R.string.doubt_beef
        TasteFamily.CHICKEN -> R.string.doubt_chicken
        TasteFamily.FISH -> R.string.doubt_fish
        TasteFamily.SEAFOOD -> R.string.doubt_seafood
        TasteFamily.SPICY -> R.string.doubt_spicy
        TasteFamily.MUSHROOM -> R.string.doubt_mushroom
        TasteFamily.VEGETABLES -> R.string.doubt_vegetables
        TasteFamily.SWEET -> R.string.doubt_sweet
        TasteFamily.FRIED -> R.string.doubt_fried
        TasteFamily.PIZZA -> R.string.doubt_pizza
        TasteFamily.BURGER -> R.string.doubt_burger
        TasteFamily.RICE -> R.string.doubt_rice
        TasteFamily.NOODLES -> R.string.doubt_noodles
    }

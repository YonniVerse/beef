package mg.beef.app.feature.taste.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.feature.menu.ui.ariary
import mg.beef.app.feature.place.ui.namesTogether
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.taste.domain.SuggestionReason
import mg.beef.app.feature.taste.domain.TasteFamily

/** Avec son article, en minuscule : « le fromage ». */
@get:StringRes
val TasteFamily.label: Int
    get() = when (this) {
        TasteFamily.CHEESE -> R.string.taste_cheese
        TasteFamily.PORK -> R.string.taste_pork
        TasteFamily.BEEF -> R.string.taste_beef
        TasteFamily.CHICKEN -> R.string.taste_chicken
        TasteFamily.FISH -> R.string.taste_fish
        TasteFamily.SEAFOOD -> R.string.taste_seafood
        TasteFamily.SPICY -> R.string.taste_spicy
        TasteFamily.MUSHROOM -> R.string.taste_mushroom
        TasteFamily.VEGETABLES -> R.string.taste_vegetables
        TasteFamily.SWEET -> R.string.taste_sweet
        TasteFamily.FRIED -> R.string.taste_fried
        TasteFamily.PIZZA -> R.string.taste_pizza
        TasteFamily.BURGER -> R.string.taste_burger
        TasteFamily.RICE -> R.string.taste_rice
        TasteFamily.NOODLES -> R.string.taste_noodles
    }

/** Pourquoi c'est proposé, en une phrase. */
@Composable
fun SuggestionReason.sentence(crew: Crew): String = when (this) {
    is SuggestionReason.LovedFamily -> sentence(crew)
    is SuggestionReason.Favorite -> sentence(crew)
    is SuggestionReason.NewDishes -> pluralStringResource(R.plurals.reason_new_dishes, count, count)
    is SuggestionReason.UnderBudget -> stringResource(R.string.reason_under_budget, ariary(leftAriary))
}

@Composable
private fun SuggestionReason.LovedFamily.sentence(crew: Crew): String {
    val (names, isSelf) = people(crew, personIds)
    val food = stringResource(family.label)
    return when {
        isSelf && names.isEmpty() -> stringResource(R.string.reason_love_self, food)
        isSelf -> stringResource(R.string.reason_love_with_self, names.together(), food)
        names.size == 1 -> stringResource(R.string.reason_love_one, names.first(), food)
        else -> stringResource(R.string.reason_love_several, names.together(), food)
    }
}

@Composable
private fun SuggestionReason.Favorite.sentence(crew: Crew): String {
    val (names, isSelf) = people(crew, personIds)
    return when {
        isSelf && names.isEmpty() -> stringResource(R.string.reason_favorite_self)
        isSelf -> stringResource(R.string.reason_favorite_with_self, names.together())
        names.size == 1 -> stringResource(R.string.reason_favorite_one, names.first())
        else -> stringResource(R.string.reason_favorite_several, names.together())
    }
}

/** Les autres par leur nom, et si j'en suis. */
private fun people(crew: Crew, ids: List<String>): Pair<List<String>, Boolean> =
    crew.members.filter { it.id in ids && it.id != crew.selfId }.map { it.name } to (crew.selfId in ids)

@Composable
private fun List<String>.together(): String = singleOrNull() ?: namesTogether(this)

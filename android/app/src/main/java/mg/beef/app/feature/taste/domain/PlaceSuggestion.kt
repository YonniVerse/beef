package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishSize
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place

/** En ariary. [isPerPerson] : chacun paie sa part, et le plat d'une personne ne dépasse pas ce montant. */
data class Budget(val ariary: Long, val isPerPerson: Boolean = false) {
    fun totalFor(personCount: Int): Long = if (isPerPerson) ariary * personCount else ariary
}

/**
 * Sans [budget], les prix ne comptent pas : c'est la demande du tirage. Sans [here], la distance non plus.
 * [isShared] : des pizzas à partager là où il y en a, au lieu d'un plat chacun.
 */
data class PlaceRequest(
    val personIds: List<String>,
    val budget: Budget? = null,
    val here: GeoPoint? = null,
    val hasBars: Boolean = false,
    val isShared: Boolean = false
)

/**
 * Un plat à commander et ceux qui le mangent. [doubtIds] : la carte ne dit pas s'il contient ce que ces personnes ne
 * mangent jamais, détaillé dans [doubts].
 */
data class SuggestedPlate(
    val dish: Dish,
    val size: DishSize,
    val personIds: List<String>,
    val newForIds: List<String> = emptyList(),
    val doubtIds: List<String> = emptyList(),
    val doubts: List<TasteFamily> = emptyList()
) {
    val isShared: Boolean get() = personIds.size > 1
}

/** [isExact] à faux : un prix manque, ce total est un « au moins ». */
data class PlanTotal(val ariary: Long, val isExact: Boolean)

/** Un fait vérifiable, à mettre en phrase par l'écran. */
sealed interface SuggestionReason {
    /** Ces personnes aiment [family], et le plat qui leur est proposé en contient. */
    data class LovedFamily(val family: TasteFamily, val personIds: List<String>) : SuggestionReason

    /** Ces personnes présentes ont mis le lieu en favori. */
    data class Favorite(val personIds: List<String>) : SuggestionReason

    /** Plats de la carte que le groupe n'a jamais goûtés. */
    data class NewDishes(val count: Int) : SuggestionReason

    /** Ce qui reste du budget du groupe, en ariary. */
    data class UnderBudget(val leftAriary: Long) : SuggestionReason
}

/** [plates] est vide pour un lieu dont on n'a pas la carte. [score] sert au classement et au tirage, pas à l'écran. */
data class PlaceSuggestion(
    val place: Place,
    val plates: List<SuggestedPlate>,
    val total: PlanTotal,
    val score: Double,
    val reasons: List<SuggestionReason>
)

/**
 * Du meilleur au moins bon. [toCheck] : un prix ou la carte manque, on ne peut pas promettre le budget.
 * [littleKnownIds] : personnes dont on ne sait presque rien, à inviter à dire leurs goûts.
 */
data class PlaceSuggestions(
    val fitting: List<PlaceSuggestion> = emptyList(),
    val toCheck: List<PlaceSuggestion> = emptyList(),
    val littleKnownIds: List<String> = emptyList()
)

/** Plat d'une carte classé pour une ou plusieurs personnes. [doubtIds] : il contient peut-être ce qu'elles évitent. */
data class DishSuggestion(
    val dish: Dish,
    val score: Double,
    val newForIds: List<String>,
    val doubtIds: List<String>,
    val reason: SuggestionReason.LovedFamily?
)

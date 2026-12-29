package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.place.domain.Place

/** Les plus parlantes d'abord. */
internal fun findReasons(
    place: Place,
    dishes: List<ExplainedDish>,
    request: PlaceRequest,
    total: PlanTotal
): List<SuggestionReason> {
    val fans = request.personIds.filter { it in place.fanIds }
    val left = request.budget?.totalFor(request.personIds.size)?.minus(total.ariary) ?: 0
    return listOfNotNull(
        dishes.findLovedFamily(),
        SuggestionReason.Favorite(fans).takeIf { fans.isNotEmpty() },
        SuggestionReason.NewDishes(place.leftCount).takeIf { place.leftCount > 0 },
        SuggestionReason.UnderBudget(left).takeIf { total.isExact && left > 0 }
    ).take(TasteSettings.MOST_REASONS)
}

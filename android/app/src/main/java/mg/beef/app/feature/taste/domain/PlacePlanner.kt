package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.place.domain.Place

/** Sans carte, on ne sait rien du lieu : ni envie, ni rejet. */
private const val UNKNOWN_CARD_LIKING = 0.0

/** Un lieu à la fois, pour des personnes et une demande déjà connues. */
internal class PlacePlanner(
    private val planner: MealPlanner,
    private val request: PlaceRequest,
    private val score: PlaceScore
) {
    /** Rend `null` si quelqu'un n'a rien à y manger, ou si le budget ne suffit pas. */
    fun suggest(place: Place): PlaceSuggestion? {
        val card = place.dishes.filter { it.isOffered }.map { ReadDish(it) }
        // Sans carte, le lieu reste proposé : on ne sait simplement pas quoi y prendre.
        if (card.isEmpty()) return describe(place, MealPlan(emptyList(), UNKNOWN_CARD_LIKING), emptyList())
        return planner.plan(card)?.let { plan -> describe(place, plan, plan.explain(card)) }
    }

    private fun describe(place: Place, plan: MealPlan, explained: List<ExplainedDish>): PlaceSuggestion {
        val prices = plan.plates.map { it.size.price }
        val total = PlanTotal(
            ariary = prices.sumOf { it ?: 0 },
            isExact = prices.isNotEmpty() && prices.all { it != null }
        )
        return PlaceSuggestion(
            place = place,
            plates = plan.plates.map { it.toPlate() },
            total = total,
            score = score.of(place, plan.liking),
            reasons = findReasons(place, explained, request, total)
        )
    }
}

private fun MealPlan.explain(card: List<ReadDish>): List<ExplainedDish> {
    val makeups = card.associate { it.dish.id to it.makeup }
    return plates.flatMap { plate ->
        plate.eaters.map { (person, _) -> ExplainedDish(person, makeups.getValue(plate.dish.id).families) }
    }
}

private fun ServedPlate.toPlate() = SuggestedPlate(
    dish = dish,
    size = size,
    personIds = eaters.map { (person, _) -> person.id },
    newForIds = eaters.filter { (_, appeal) -> appeal.isNew }.map { (person, _) -> person.id },
    doubtIds = eaters.filter { (_, appeal) -> appeal.hasDoubt }.map { (person, _) -> person.id },
    doubts = eaters.flatMap { (_, appeal) -> appeal.doubts }.distinct().sorted()
)

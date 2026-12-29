package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.place.domain.Place

/** Sans carte, on ne sait rien du lieu : ni envie, ni rejet. */
private const val UNKNOWN_CARD_LIKING = 0.0

/** Un lieu à la fois, pour des personnes et une demande déjà connues. */
internal class PlacePlanner(
    private val judge: DishJudge,
    private val people: List<PersonTaste>,
    private val request: PlaceRequest,
    private val score: PlaceScore
) {
    /** Rend `null` si quelqu'un n'a rien à y manger, ou si le budget ne suffit pas. */
    fun suggest(place: Place): PlaceSuggestion? {
        val card = place.dishes.filter { it.isOffered }.map { ReadDish(it) }
        // Sans carte, le lieu reste proposé : on ne sait simplement pas quoi y prendre.
        if (card.isEmpty()) return describe(place, emptyList(), emptyList())
        return people.map { judge.findOptions(card, it) }.planUnder(request.budget)?.let { explain(place, card, it) }
    }

    private fun explain(place: Place, card: List<ReadDish>, plan: List<MealOption>): PlaceSuggestion {
        val makeups = card.associate { it.dish.id to it.makeup }
        val explained = people.zip(plan) { person, option ->
            ExplainedDish(person, makeups.getValue(option.dish.id).families)
        }
        return describe(place, plan, explained)
    }

    private fun describe(place: Place, plan: List<MealOption>, explained: List<ExplainedDish>): PlaceSuggestion {
        val total = PlanTotal(
            ariary = plan.sumOf { it.price },
            isExact = plan.isNotEmpty() && plan.all { it.size.price != null }
        )
        val liking = if (plan.isEmpty()) UNKNOWN_CARD_LIKING else plan.map { it.liking }.toGroupLiking()
        return PlaceSuggestion(
            place = place,
            picks = people.zip(plan) { person, option -> option.toPick(person.id) },
            total = total,
            score = score.of(place, liking),
            reasons = findReasons(place, explained, request, total)
        )
    }
}

private fun MealOption.toPick(personId: String) =
    DishPick(personId, dish, size, isNew = appeal.isNew, hasDoubt = appeal.hasDoubt)

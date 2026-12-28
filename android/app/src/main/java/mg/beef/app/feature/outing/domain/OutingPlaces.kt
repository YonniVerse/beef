package mg.beef.app.feature.outing.domain

import mg.beef.app.core.domain.toSearchText
import mg.beef.app.feature.place.domain.Place

private const val MAX_PLACES = 12

/** Le lieu choisi, puis mes favoris, puis là où la bande a mangé dernièrement. Un lieu fermé n'est plus proposé. */
fun List<Place>.suggestedFor(selectedId: String?, meals: List<CalendarMeal>): List<Place> {
    val open = filter { !it.isClosed || it.id == selectedId }.associateBy { it.id }
    val favorites = open.values.filter { it.isFavorite }.map { it.id }
    val recents = meals.sortedByDescending { it.eatenAt }.map { it.placeId }
    return (listOfNotNull(selectedId) + favorites + recents).distinct().mapNotNull(open::get).take(MAX_PLACES)
}

/** Lieux ouverts dont le nom, ou un autre nom, contient ce qui est tapé. */
fun List<Place>.named(typed: String): List<Place> {
    val query = typed.toSearchText()
    return filter { place -> !place.isClosed && (place.aliases + place.name).any { query in it.toSearchText() } }
        .take(MAX_PLACES)
}

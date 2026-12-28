package mg.beef.app.feature.outing.domain

import mg.beef.app.core.domain.toSearchText
import mg.beef.app.feature.place.domain.Place

private const val MAX_PLACES = 12

/** Le lieu choisi, puis mes favoris, puis là où la bande a mangé dernièrement. Ni fermé, ni masqué. */
fun List<Place>.suggestedFor(selectedId: String?, meals: List<CalendarMeal>): List<Place> {
    val open = filter { it.isOffered || it.id == selectedId }.associateBy { it.id }
    val favorites = open.values.filter { it.isFavorite }.map { it.id }
    val recents = meals.sortedByDescending { it.eatenAt }.map { it.placeId }
    return (listOfNotNull(selectedId) + favorites + recents).distinct().mapNotNull(open::get).take(MAX_PLACES)
}

private val Place.isOffered: Boolean get() = !isClosed && !isHidden

/** Lieux ouverts dont le nom, ou un autre nom, contient ce qui est tapé. */
fun List<Place>.named(typed: String): List<Place> {
    val query = typed.toSearchText()
    return filter { place -> place.isOffered && (place.aliases + place.name).any { query in it.toSearchText() } }
        .take(MAX_PLACES)
}

package mg.beef.app.feature.choose.domain

import mg.beef.app.core.domain.toSearchText
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType

/** Filtres cumulés. Sans type coché, tous les types passent. */
data class PlaceFilter(
    val types: Set<PlaceType> = emptySet(),
    val isFavorite: Boolean = false,
    val isUntested: Boolean = false,
    val isUnfinished: Boolean = false
) {
    val isEmpty: Boolean get() = this == PlaceFilter()

    fun accepts(place: Place): Boolean = (types.isEmpty() || place.type in types) &&
        (!isFavorite || place.fanIds.isNotEmpty()) &&
        (!isUntested || !place.isTasted) &&
        (!isUnfinished || place.isUnfinished)
}

/** [dishName] est le plat qui a fait trouver le lieu, quand ni son nom ni son type ne suffisaient. */
data class FoundPlace(val place: Place, val dishName: String? = null)

/** Textes préparés une fois : la recherche se refait à chaque lettre, sur plus de mille plats. */
class PlaceSearch(places: List<Place>, typeNamesOf: (Place) -> List<String>) {
    private class Entry(val place: Place, val names: String, val types: String)

    private val entries = places.map { place ->
        Entry(
            place = place,
            names = (listOf(place.name) + place.aliases).joinToString("\n").toSearchText(),
            types = typeNamesOf(place).joinToString("\n").toSearchText()
        )
    }

    /** Les noms d'abord, puis les types, puis les plats. Dans chaque groupe, l'ordre reçu est gardé. */
    fun find(typed: String, filter: PlaceFilter = PlaceFilter()): List<FoundPlace> {
        val query = typed.toSearchText()
        val kept = entries.filter { filter.accepts(it.place) }
        if (query.isEmpty()) return kept.map { FoundPlace(it.place) }
        val (byName, others) = kept.partition { it.names.hasWords(query) }
        val (byType, rest) = others.partition { it.types.hasWords(query) }
        val byDish = rest.mapNotNull { entry ->
            entry.place.dishes.find { it.matches(query) }?.let { FoundPlace(entry.place, it.name) }
        }
        return (byName + byType).map { FoundPlace(it.place) } + byDish
    }
}

private fun String.hasWords(query: String): Boolean = query.split(' ').all { it in this }

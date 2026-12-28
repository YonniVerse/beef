package mg.beef.app.feature.place.domain

import mg.beef.app.feature.menu.domain.Dish

/** Mêmes valeurs que le serveur. */
enum class PlaceType(val code: String) {
    RESTAURANT("restaurant"),
    FAST_FOOD("fast_food"),
    CAFE("cafe"),
    BAR("bar"),
    STREET_FOOD("street_food")
}

/** Lieu commun à tous, avec sa carte et ce que la bande y a goûté. */
data class Place(
    val id: String,
    val name: String,
    val type: PlaceType,
    val position: GeoPoint,
    val servesPizza: Boolean = false,
    val address: String? = null,
    val photo: String? = null,
    val dishes: List<Dish> = emptyList()
) {
    /** Boissons et suppléments ne font pas avancer la carte. */
    val countedCount: Int = dishes.count { it.isCounted }
    val tastedCount: Int = dishes.count { it.isCounted && it.isTasted }
    val isTasted: Boolean = dishes.any { it.isTasted }
    val isFullyTasted: Boolean get() = countedCount > 0 && tastedCount == countedCount
    val tastedShare: Float get() = if (countedCount == 0) 0f else tastedCount.toFloat() / countedCount
}

/** Endroit où l'on mange ce qu'on a emporté ou fait livrer : ni carte, ni commande. */
data class Spot(val id: String, val name: String, val aliases: List<String>, val position: GeoPoint)

/** Range les lieux de proche en proche, pour que deux fiches voisines soient aussi voisines sur le plan. */
fun List<Place>.orderedFrom(start: GeoPoint): List<Place> {
    val remaining = toMutableList()
    var here = start
    return buildList {
        while (remaining.isNotEmpty()) {
            val nearest = remaining.minBy { here.metersTo(it.position) }
            remaining.remove(nearest)
            add(nearest)
            here = nearest.position
        }
    }
}

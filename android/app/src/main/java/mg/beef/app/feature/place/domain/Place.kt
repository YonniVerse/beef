package mg.beef.app.feature.place.domain

/** Mêmes valeurs que le serveur. */
enum class PlaceType(val code: String) {
    RESTAURANT("restaurant"),
    FAST_FOOD("fast_food"),
    CAFE("cafe"),
    BAR("bar"),
    STREET_FOOD("street_food")
}

/** [rating] reste vide tant que les notes du repas ne sont pas révélées. */
data class Dish(
    val id: String,
    val name: String,
    val ingredients: String,
    val isTasted: Boolean = false,
    val rating: Double? = null,
    val photo: String? = null
)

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
    val tastedCount: Int get() = dishes.count { it.isTasted }
    val isTasted: Boolean get() = tastedCount > 0
    val isFullyTasted: Boolean get() = dishes.isNotEmpty() && tastedCount == dishes.size
    val tastedShare: Float get() = if (dishes.isEmpty()) 0f else tastedCount.toFloat() / dishes.size
}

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

package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place

/** Bonus et malus d'un lieu, tous bornés : ils départagent sans renverser les goûts. */
internal class PlaceScore(private val request: PlaceRequest, eaten: List<EatenDish>, private val now: Long) {
    private val lastVisits = eaten.filter { it.personId in request.personIds }.groupBy { it.placeId }
        .mapValues { (_, dishes) -> dishes.maxOf { it.eatenAt } }

    fun of(place: Place, groupLiking: Double): Double {
        val fans = place.fanIds.count { it in request.personIds }
        val newShare = if (place.countedCount == 0) 0.0 else place.leftCount.toDouble() / place.countedCount
        return groupLiking +
            TasteSettings.FAVORITE_BONUS * fans / request.personIds.size +
            TasteSettings.DISCOVERY_BONUS * newShare -
            TasteSettings.DISTANCE_COST * farnessOf(place, request.here) -
            TasteSettings.RECENT_VISIT_COST * recencyOf(place)
    }

    /** De 0 ici à 1 au-delà de [TasteSettings.FAR_METERS]. */
    private fun farnessOf(place: Place, here: GeoPoint?): Double =
        here?.let { (it.metersTo(place.position) / TasteSettings.FAR_METERS).coerceAtMost(1.0) } ?: 0.0

    /** De 1 aujourd'hui à 0 au bout de [TasteSettings.RECENT_DAYS]. */
    private fun recencyOf(place: Place): Double = lastVisits[place.id]
        ?.let { (1 - daysBetween(it, now) / TasteSettings.RECENT_DAYS).coerceAtLeast(0.0) } ?: 0.0
}

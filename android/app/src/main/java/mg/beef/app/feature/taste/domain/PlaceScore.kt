package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place

/** Bonus et malus d'un lieu, tous bornés : ils départagent sans renverser les goûts. */
internal class PlaceScore(private val request: PlaceRequest, memory: TasteMemory, private val now: Long) {
    private val lastSkips = memory.skips.groupBy { it.placeId }
        .mapValues { (_, skips) -> skips.maxOf { it.skippedAt } }
    private val lastVisits = memory.eaten.filter { it.personId in request.personIds }.groupBy { it.placeId }
        .mapValues { (_, dishes) -> dishes.maxOf { it.eatenAt } }

    fun of(place: Place, groupLiking: Double): Double {
        val fans = place.fanIds.count { it in request.personIds }
        val newShare = if (place.countedCount == 0) 0.0 else place.leftCount.toDouble() / place.countedCount
        return groupLiking +
            TasteSettings.FAVORITE_BONUS * fans / request.personIds.size +
            TasteSettings.DISCOVERY_BONUS * newShare -
            TasteSettings.DISTANCE_COST * farnessOf(place, request.here) -
            TasteSettings.RECENT_VISIT_COST * freshnessOf(lastVisits[place.id], TasteSettings.RECENT_DAYS) -
            TasteSettings.SKIP_COST * freshnessOf(lastSkips[place.id], TasteSettings.SKIP_DAYS)
    }

    /** De 0 ici à 1 au-delà de [TasteSettings.FAR_METERS]. */
    private fun farnessOf(place: Place, here: GeoPoint?): Double =
        here?.let { (it.metersTo(place.position) / TasteSettings.FAR_METERS).coerceAtMost(1.0) } ?: 0.0

    /** De 1 aujourd'hui à 0 au bout de [days]. */
    private fun freshnessOf(moment: Long?, days: Double): Double =
        moment?.let { (1 - daysBetween(it, now) / days).coerceAtLeast(0.0) } ?: 0.0
}

package mg.beef.app.feature.map.domain

import kotlin.math.abs
import mg.beef.app.feature.place.domain.GeoPoint

/**
 * Centre du plan pour une position des fiches : 1,5 est à mi-chemin entre la deuxième et la troisième.
 *
 * Si le plan a été déplacé à la main, il ne saute pas au début du geste : l'écart se résorbe en une fiche.
 */
class CardFollow(private val stops: List<GeoPoint>) {
    private var grabbedAt = 0f
    private var gap = GeoPoint(0.0, 0.0)
    private var remainingGap = 0f

    fun grab(position: Float, center: GeoPoint) {
        val expected = between(position)
        grabbedAt = position
        gap = GeoPoint(center.longitude - expected.longitude, center.latitude - expected.latitude)
        remainingGap = 1f
    }

    fun centerAt(position: Float): GeoPoint {
        remainingGap = minOf(remainingGap, 1f - abs(position - grabbedAt).coerceAtMost(1f))
        val expected = between(position)
        return GeoPoint(
            expected.longitude + gap.longitude * remainingGap,
            expected.latitude + gap.latitude * remainingGap
        )
    }

    private fun between(position: Float): GeoPoint {
        val bounded = position.coerceIn(0f, stops.lastIndex.toFloat())
        val start = stops[bounded.toInt()]
        val end = stops[(bounded.toInt() + 1).coerceAtMost(stops.lastIndex)]
        val share = bounded - bounded.toInt()
        return GeoPoint(
            start.longitude + (end.longitude - start.longitude) * share,
            start.latitude + (end.latitude - start.latitude) * share
        )
    }
}

package mg.beef.app.feature.choose.domain

import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place

/** [meters] est nul pour toute la ville. */
enum class Radius(val meters: Int?) {
    CLOSE(meters = 200),
    WALK(meters = 500),
    FAR(meters = 1000),
    CITY(meters = null)
}

data class NearbyPlace(val place: Place, val meters: Double)

/** Du plus proche au plus loin, sans les lieux fermés pour de bon. */
fun List<Place>.around(center: GeoPoint, radius: Radius): List<NearbyPlace> =
    filterNot { it.isClosed }.map { NearbyPlace(it, center.metersTo(it.position)) }
        .filter { radius.meters == null || it.meters <= radius.meters }
        .sortedBy { it.meters }

package mg.beef.app.feature.addplace.domain

import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType

private const val SAME_PLACE_METERS = 100.0

@JvmInline
value class PlaceName private constructor(val value: String) {
    companion object {
        const val MAX_LENGTH = 80

        /** Rend `null` pour un nom vide ou trop long, une fois les espaces en trop retirés comme le fait le serveur. */
        fun parse(typed: String): PlaceName? =
            typed.trim().replace(Regex("\\s+"), " ").takeIf { it.length in 1..MAX_LENGTH }?.let(::PlaceName)
    }
}

data class PlaceDraft(val name: PlaceName, val type: PlaceType, val position: GeoPoint) {
    /** Un lieu du même nom à moins de 100 m est sans doute le même. Un lieu masqué ne compte pas pour le serveur. */
    fun findTwin(places: List<Place>): Place? = places.filterNot { it.isHidden }.find {
        it.name.equals(name.value, ignoreCase = true) && it.position.metersTo(position) < SAME_PLACE_METERS
    }
}

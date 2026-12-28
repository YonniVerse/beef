package mg.beef.app.feature.addplace.domain

import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType

private const val SAME_POINT_METERS = 1.0

enum class PlaceEditError { INVALID_NAME, OUT_OF_CITY }

/** Ce que la personne a écrit sur un lieu déjà là. */
data class PlaceEdit(val name: String, val address: String, val type: PlaceType, val position: GeoPoint) {
    fun problem(): PlaceEditError? = when {
        PlaceName.parse(name) == null -> PlaceEditError.INVALID_NAME
        !CityArea.contains(position) -> PlaceEditError.OUT_OF_CITY
        else -> null
    }

    /** Le plan arrondit son centre : un écart invisible n'est pas un déplacement. */
    fun applyTo(place: Place): Place = place.copy(
        name = PlaceName.parse(name)?.value ?: place.name,
        address = address.trim().ifEmpty { null },
        type = type,
        position = if (position.metersTo(place.position) < SAME_POINT_METERS) place.position else position
    )

    companion object {
        const val MAX_ADDRESS_LENGTH = 160
    }
}

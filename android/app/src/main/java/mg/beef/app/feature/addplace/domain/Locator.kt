package mg.beef.app.feature.addplace.domain

import mg.beef.app.feature.place.domain.GeoPoint

data class Fix(val position: GeoPoint, val accuracyMeters: Int)

/** Position actuelle, une seule fois, ou `null` si le téléphone ne la trouve pas. */
fun interface Locator {
    suspend fun locate(): Fix?
}

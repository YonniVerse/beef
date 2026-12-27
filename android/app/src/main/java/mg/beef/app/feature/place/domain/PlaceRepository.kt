package mg.beef.app.feature.place.domain

import kotlinx.coroutines.flow.Flow

/** Saisie que le serveur a refusée pour de bon, à annoncer une fois. */
data class PlaceRefusal(val id: Long, val placeName: String, val isDuplicate: Boolean)

interface PlaceRepository {
    val places: Flow<List<Place>>

    val refusal: Flow<PlaceRefusal?>

    /** Le lieu apparaît tout de suite et part au serveur dès que possible. */
    suspend fun add(place: Place)

    suspend fun dismissRefusal(id: Long)
}

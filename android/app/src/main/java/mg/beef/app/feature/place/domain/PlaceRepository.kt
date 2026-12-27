package mg.beef.app.feature.place.domain

import kotlinx.coroutines.flow.Flow

interface PlaceRepository {
    /** Échoue avec une `IOException` si les lieux embarqués sont illisibles. */
    val places: Flow<List<Place>>

    suspend fun add(place: Place)
}

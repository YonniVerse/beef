package mg.beef.app.feature.place

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceRefusal
import mg.beef.app.feature.place.domain.PlaceRepository

class MemoryPlaces : PlaceRepository {
    override val places = MutableStateFlow(emptyList<Place>())
    override val refusal = MutableStateFlow<PlaceRefusal?>(null)

    override suspend fun add(place: Place) = places.update { it + place }

    override suspend fun dismissRefusal(id: Long) = refusal.update { null }
}

package mg.beef.app.feature.place

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import mg.beef.app.core.domain.Refusal
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceRepository
import mg.beef.app.feature.place.domain.Spot

class MemoryPlaces : PlaceRepository {
    override val places = MutableStateFlow(emptyList<Place>())
    override val spots = MutableStateFlow(emptyList<Spot>())
    override val refusal = MutableStateFlow<Refusal?>(null)

    override suspend fun add(place: Place) = places.update { it + place }

    override suspend fun correct(before: Place, after: Place) = places.update { known ->
        known.map { if (it.id == after.id) after else it }
    }

    override suspend fun setFavorite(placeId: String, isFavorite: Boolean) = places.update { known ->
        known.map { if (it.id == placeId) it.copy(isFavorite = isFavorite) else it }
    }

    override suspend fun dismissRefusal(id: Long) = refusal.update { null }
}

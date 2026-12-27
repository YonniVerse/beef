package mg.beef.app.feature.place.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceRepository

/** Lieux de l'APK, et ceux ajoutés depuis l'ouverture de l'app. Room prendra la suite pour les garder. */
class EmbeddedPlaceRepository(
    private val readJson: () -> String,
    private val complete: (List<Place>) -> List<Place>,
    private val ioDispatcher: CoroutineDispatcher
) : PlaceRepository {
    private val added = MutableStateFlow(emptyList<Place>())

    override val places: Flow<List<Place>> = flow {
        val embedded = complete(parsePlaces(readJson()))
        emitAll(added.map { embedded + it })
    }.flowOn(ioDispatcher)

    override suspend fun add(place: Place) = added.update { it + place }
}

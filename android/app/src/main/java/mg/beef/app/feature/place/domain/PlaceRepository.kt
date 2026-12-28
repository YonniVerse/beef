package mg.beef.app.feature.place.domain

import kotlinx.coroutines.flow.Flow
import mg.beef.app.core.domain.Refusal

interface PlaceRepository {
    val places: Flow<List<Place>>

    val spots: Flow<List<Spot>>

    /** Première saisie refusée à annoncer, quelle qu'elle soit. */
    val refusal: Flow<Refusal?>

    /** Le lieu apparaît tout de suite et part au serveur dès que possible. */
    suspend fun add(place: Place)

    suspend fun dismissRefusal(id: Long)
}

package mg.beef.app.feature.place.domain

import kotlinx.coroutines.flow.Flow
import mg.beef.app.core.domain.Refusal

interface PlaceRepository {
    /** Lieux masqués compris : un ancien repas y mène encore. */
    val places: Flow<List<Place>>

    val spots: Flow<List<Spot>>

    /** Première saisie refusée à annoncer, quelle qu'elle soit. */
    val refusal: Flow<Refusal?>

    /** Le lieu apparaît tout de suite et part au serveur dès que possible. */
    suspend fun add(place: Place)

    /** Nom, type, adresse et position. N'envoie que ce qui a changé. */
    suspend fun correct(before: Place, after: Place)

    /** Mon favori, visible de toute la bande. Changé tout de suite ici, envoyé dès que possible. */
    suspend fun setFavorite(placeId: String, isFavorite: Boolean)

    suspend fun dismissRefusal(id: Long)
}

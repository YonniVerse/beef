package mg.beef.app.feature.meal.domain

import kotlinx.coroutines.flow.Flow

/** Brouillon du repas en cours, un seul à la fois. Il reste si l'app se ferme. */
interface MealDraftRepository {
    /** Personne connectée sur ce téléphone. */
    suspend fun selfId(): String

    suspend fun load(): MealDraft?

    suspend fun save(draft: MealDraft)

    suspend fun discard(draft: MealDraft)

    /** Remplace le brouillon par un repas, visible tout de suite et envoyé dès que possible. */
    suspend fun record(draft: MealDraft)
}

interface MealRepository {
    /** `null` si le repas n'est plus là. */
    fun observe(mealId: String): Flow<Meal?>

    /** Relit le repas chez le serveur : révélation, adresses de photos encore valables. Sans effet hors ligne. */
    suspend fun refresh(mealId: String)

    suspend fun rate(mealId: String, rating: MealRating)

    suspend fun addPhotos(mealId: String, photoIds: List<String>)

    suspend fun markRevealSeen(mealId: String)
}

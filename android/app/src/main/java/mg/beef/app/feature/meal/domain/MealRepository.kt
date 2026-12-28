package mg.beef.app.feature.meal.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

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

/** Moment et détails communs du repas : tout participant les corrige, et le dernier changement gagne. */
@Serializable
data class MealFacts(val eatenAt: Long, val extras: MealExtras)

/** Ce que chacun change dans un repas déjà ouvert. Visible tout de suite, envoyé dès que possible. */
interface MealEditRepository {
    /** Remplace tous les plats de [personId]. Une liste vide efface ma part. */
    suspend fun fillShare(mealId: String, personId: String, dishes: List<DishChoice>)

    /** « J'y étais » ou « Je n'y étais pas ». */
    suspend fun setPresence(mealId: String, isPresent: Boolean)

    /** N'envoie que ce qui change entre [before] et [after], pour ne pas effacer la correction d'un autre. */
    suspend fun correct(mealId: String, before: MealFacts, after: MealFacts)

    suspend fun delete(mealId: String)
}

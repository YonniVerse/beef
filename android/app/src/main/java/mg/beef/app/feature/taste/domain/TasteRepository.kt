package mg.beef.app.feature.taste.domain

import kotlinx.coroutines.flow.Flow

/** Les goûts du groupe, gardés sur le téléphone. */
interface TasteRepository {
    /** Relu à chaque changement. Une note encore secrète n'y est que si c'est la mienne. */
    val memory: Flow<TasteMemory>

    /** Mes réponses, qui remplacent toutes les précédentes. Une famille absente n'a plus de réponse. */
    suspend fun saveMyAnswers(answers: Map<TasteFamily, TasteAnswer>)

    /** « Pas ce soir » : le lieu n'est plus proposé avant demain. Reste sur ce téléphone. */
    suspend fun skipTonight(placeId: String)

    suspend fun undoSkip(placeId: String)
}

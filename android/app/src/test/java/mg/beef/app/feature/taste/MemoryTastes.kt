package mg.beef.app.feature.taste

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import mg.beef.app.feature.taste.domain.SkippedPlace
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory
import mg.beef.app.feature.taste.domain.TasteRepository

class MemoryTastes(private val selfId: String = "ana", start: TasteMemory = TasteMemory()) : TasteRepository {
    override val memory = MutableStateFlow(start)

    override suspend fun saveMyAnswers(answers: Map<TasteFamily, TasteAnswer>) =
        memory.update { it.copy(answers = it.answers + (selfId to answers)) }

    override suspend fun skipTonight(placeId: String) =
        memory.update { it.copy(skips = it.skips + SkippedPlace(placeId, skippedAt = 0, hiddenUntil = Long.MAX_VALUE)) }

    override suspend fun undoSkip(placeId: String) =
        memory.update { known -> known.copy(skips = known.skips.filter { it.placeId != placeId }) }
}

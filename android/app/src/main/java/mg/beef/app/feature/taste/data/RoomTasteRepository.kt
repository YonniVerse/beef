package mg.beef.app.feature.taste.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import mg.beef.app.feature.taste.domain.SkippedPlace
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory
import mg.beef.app.feature.taste.domain.TasteRepository

class RoomTasteRepository : TasteRepository {
    override val memory = MutableStateFlow(TasteMemory())

    override suspend fun saveMyAnswers(answers: Map<TasteFamily, TasteAnswer>) = Unit

    override suspend fun skipTonight(placeId: String) =
        memory.update { it.copy(skips = it.skips + SkippedPlace(placeId, skippedAt = 0, hiddenUntil = 0)) }

    override suspend fun undoSkip(placeId: String) =
        memory.update { known -> known.copy(skips = known.skips.filter { it.placeId != placeId }) }
}

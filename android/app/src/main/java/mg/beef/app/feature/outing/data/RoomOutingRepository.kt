package mg.beef.app.feature.outing.data

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.database.MealDao
import mg.beef.app.core.data.database.MealMemory
import mg.beef.app.feature.outing.domain.Outing
import mg.beef.app.feature.outing.domain.OutingRepository
import mg.beef.app.feature.session.domain.CrewMember

/** Repas de la bande. Les sorties prévues, elles, iront dans le calendrier. */
class RoomOutingRepository(private val meals: MealDao) : OutingRepository {
    override fun outings(): Flow<List<Outing>> =
        meals.observeMemories().map { memories -> memories.map { it.toOuting() } }.distinctUntilChanged()
}

private fun MealMemory.toOuting() = Outing(
    id = meal.id,
    title = placeName,
    date = LocalDateTime.ofInstant(Instant.ofEpochMilli(meal.eatenAt), ZoneId.systemDefault()),
    placeId = meal.placeId,
    members = participants.map { CrewMember(it.userId, it.name) },
    photo = photos.minByOrNull { it.id }?.thumbnailUrl,
    isSent = meal.revealsAt != null
)

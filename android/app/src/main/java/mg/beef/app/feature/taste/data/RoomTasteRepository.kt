package mg.beef.app.feature.taste.data

import androidx.room.withTransaction
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.MyTastesPayload
import mg.beef.app.core.data.api.TasteAnswerPayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.SkippedPlaceEntity
import mg.beef.app.core.data.database.requeue
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.taste.domain.SkipLifetime
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory
import mg.beef.app.feature.taste.domain.TasteRepository
import mg.beef.app.feature.taste.domain.findEveningEnd

/** [zone] est relue à chaque fois : le téléphone peut changer de fuseau pendant que l'app tourne. */
class RoomTasteRepository(
    private val database: BeefDatabase,
    private val scheduler: SyncScheduler,
    private val now: () -> Long,
    private val zone: () -> ZoneId
) : TasteRepository {
    override val memory: Flow<TasteMemory> = database.invalidationTracker.createFlow(
        "taste_answers",
        "skipped_places",
        "meals",
        "meal_dish_eaters",
        "menu_items",
        "outbox",
        "sync_state"
    ).map { database.withTransaction { database.readTasteMemory() } }.distinctUntilChanged()

    /** Un nouveau choix remplace celui qui attendait. */
    override suspend fun saveMyAnswers(answers: Map<TasteFamily, TasteAnswer>) {
        val payload = MyTastesPayload(answers.map { (family, answer) -> TasteAnswerPayload(family.code, answer.code) })
        database.withTransaction {
            val selfId = database.syncState().current()?.userId ?: return@withTransaction
            database.requeue(EntryKind.SET_TASTES, selfId, BeefJson.encodeToString(payload), parentId = selfId)
        }
        scheduler.request()
    }

    override suspend fun skipTonight(placeId: String) {
        val skippedAt = now()
        database.withTransaction {
            database.skippedPlaces.removeBefore(skippedAt - SkipLifetime.inWholeMilliseconds)
            database.skippedPlaces.save(SkippedPlaceEntity(placeId, skippedAt, findEveningEnd(skippedAt, zone())))
        }
    }

    override suspend fun undoSkip(placeId: String) = database.skippedPlaces.undo(placeId, now())
}

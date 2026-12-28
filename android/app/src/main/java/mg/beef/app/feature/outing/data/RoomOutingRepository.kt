package mg.beef.app.feature.outing.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.NewOutingPayload
import mg.beef.app.core.data.api.OutingAnswerPayload
import mg.beef.app.core.data.api.toWireDate
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.queue
import mg.beef.app.core.data.database.requeue
import mg.beef.app.core.data.newId
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.domain.OutingKinds
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.outing.domain.CalendarMeal
import mg.beef.app.feature.outing.domain.OutingAnswer
import mg.beef.app.feature.outing.domain.OutingRepository
import mg.beef.app.feature.outing.domain.PlannedOuting

private const val EMPTY_BODY = ""

/** La sortie reçue ne change pas ici : ce qui attend se superpose à la lecture, et un refus s'efface donc seul. */
class RoomOutingRepository(private val database: BeefDatabase, private val scheduler: SyncScheduler) :
    OutingRepository {
    private val changes = database.invalidationTracker.createFlow(
        "outings",
        "outing_answers",
        "meals",
        "places",
        "photos",
        "outbox",
        "sync_state"
    )

    // Lu d'un seul bloc : une saisie envoyée quitte la file au moment où elle rejoint la sortie.
    override fun plannedOutings(): Flow<List<PlannedOuting>> = changes.map {
        database.withTransaction {
            val selfId = database.syncState().current()?.userId.orEmpty()
            database.plans().openOutings().withPending(database.outbox().ofKinds(OutingKinds), selfId)
        }
    }.distinctUntilChanged()

    override fun calendarMeals(): Flow<List<CalendarMeal>> = changes.map {
        database.withTransaction {
            val deletedPhotos = database.outbox().ofKinds(setOf(EntryKind.DELETE_PHOTO)).map { it.subjectId }
            database.meals().memories().map { it.toCalendarMeal(deletedPhotos) }
        }
    }.distinctUntilChanged()

    override suspend fun propose(plannedAt: Long, placeId: String?): String {
        val id = newId()
        val body = BeefJson.encodeToString(NewOutingPayload(id, plannedAt.toWireDate(), placeId))
        write { database.queue(EntryKind.ADD_OUTING, id, body) }
        return id
    }

    override suspend fun change(id: String, plannedAt: Long, placeId: String?) {
        // Un lieu nul est écrit : il efface le lieu chez le serveur.
        val body = buildJsonObject {
            put("plannedAt", plannedAt.toWireDate())
            put("placeId", placeId)
        }
        write { database.requeue(EntryKind.CHANGE_OUTING, id, body.toString(), id) }
    }

    override suspend fun answer(id: String, answer: OutingAnswer) {
        val body = BeefJson.encodeToString(OutingAnswerPayload(answer.code))
        write { database.requeue(EntryKind.ANSWER_OUTING, id, body, id) }
    }

    /**
     * L'annulation part même si l'ajout attendait encore : il a pu arriver sans que sa réponse nous parvienne. Le
     * serveur répond « introuvable » sinon, et la bande n'est prévenue de rien.
     */
    override suspend fun cancel(id: String) = write {
        database.outbox().removeEntry(EntryKind.ADD_OUTING, id, parentId = null)
        database.outbox().removeDependents(id)
        database.queue(EntryKind.DELETE_OUTING, id, EMPTY_BODY, id)
    }

    private suspend fun write(change: suspend () -> Unit) {
        database.withTransaction { change() }
        scheduler.request()
    }
}

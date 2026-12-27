package mg.beef.app.core.sync

import androidx.room.withTransaction
import mg.beef.app.core.data.api.SyncPayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.OutboxKind
import mg.beef.app.core.data.database.RefusalEntity
import mg.beef.app.core.data.database.SyncStateEntity

/** Écritures de la synchronisation. Chacune est entière ou n'a pas lieu. */
class SyncStore(private val database: BeefDatabase) {
    private val state = database.syncState()
    private val outbox = database.outbox()

    suspend fun state(): SyncStateEntity? = state.current()

    suspend fun pauseUntil(until: Long) = state.pauseUntil(until)

    suspend fun forgetCursor() = state.saveCursor(null)

    /**
     * La page et son curseur sont gardés ensemble : une coupure fait reprendre à la page suivante, sans trou.
     * Rend `false`, sans rien écrire, si le compte ou le curseur a changé depuis la demande.
     */
    suspend fun apply(page: SyncPayload, asked: SyncStateEntity): Boolean = database.withTransaction {
        val current = state.current()
        if (current?.userId != asked.userId || current.cursor != asked.cursor) return@withTransaction false
        // Un premier passage renvoie tout mais n'annonce aucune suppression : il part donc d'une base vide.
        if (page.reset || asked.cursor == null) {
            outbox.removeOutside(page.crew?.id)
            database.clearReceived()
        }
        save(page)
        state.saveCursor(page.nextCursor)
        true
    }

    private suspend fun save(page: SyncPayload) {
        database.crews().replace(page.crew?.toRows())
        database.places().savePlaces(page.places.map { it.toRow() })
        database.places().saveMenu(page.menuItems.map { it.toRow() })
        page.meals.forEach { database.meals().replace(it.toRows()) }
        page.outings.forEach { database.plans().replaceOuting(it.toRow(), it.toAnswerRows()) }
        database.plans().replaceGoals(page.goals.map { it.toRow() })
        database.favorites().replace(page.favorites.flatMap { it.toRows() })
        database.meals().deletePhotos(page.deletions.photoIds)
        database.plans().deleteOutings(page.deletions.outingIds)
    }

    /** Première saisie de la bande du moment. */
    suspend fun nextEntry(): OutboxEntity? = outbox.next()

    suspend fun onSent(entry: OutboxEntity) = outbox.remove(entry.position)

    /** Retire la saisie et ce qu'elle avait ajouté à l'écran, et garde de quoi prévenir la personne. */
    suspend fun onRefused(entry: OutboxEntity, code: String) = database.withTransaction {
        when (entry.kind) {
            OutboxKind.ADD_PLACE -> {
                val label = database.places().nameOf(entry.subjectId).orEmpty()
                database.places().delete(entry.subjectId)
                database.refusals().add(RefusalEntity(label, code))
            }
        }
        outbox.remove(entry.position)
    }
}

/** Efface ce qui vient du serveur. Les saisies en attente restent. */
suspend fun BeefDatabase.clearReceived() {
    crews().clear()
    places().clearReceivedPlaces()
    places().clearMenu()
    favorites().clear()
    meals().clear()
    plans().clearOutings()
    plans().clearGoals()
}

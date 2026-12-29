package mg.beef.app.feature.album.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.MealMemory
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.requeue
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.album.domain.AlbumPhoto
import mg.beef.app.feature.album.domain.AlbumRepository
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.meal.data.presenceOr
import mg.beef.app.feature.meal.domain.MealRepository
import mg.beef.app.feature.meal.domain.photoRoom
import mg.beef.app.feature.meal.ui.toLocalDateTime

private val AlbumKinds =
    setOf(EntryKind.ADD_PHOTO, EntryKind.DELETE_PHOTO, EntryKind.JOIN_MEAL, EntryKind.LEAVE_MEAL)

class RoomAlbumRepository(
    private val database: BeefDatabase,
    private val meals: MealRepository,
    private val files: PhotoFiles,
    private val scheduler: SyncScheduler
) : AlbumRepository {
    private val changes = database.invalidationTracker.createFlow(
        "photos",
        "meals",
        "meal_participants",
        "places",
        "sync_state",
        "outbox"
    )

    override fun meals(): Flow<List<MealPhotos>> = changes.map {
        database.withTransaction {
            val selfId = database.syncState().current()?.userId.orEmpty()
            val pending = database.outbox().ofKinds(AlbumKinds).groupBy { it.parentId }
            database.meals().memories().map { it.toMealPhotos(selfId, pending[it.meal.id].orEmpty()) }
        }
    }.distinctUntilChanged()

    override suspend fun add(mealId: String, photoIds: List<String>) = meals.addPhotos(mealId, photoIds)

    override suspend fun refresh(mealId: String) = meals.refresh(mealId)

    /**
     * Envoyée, la photo reste dans la base, cachée tant que la demande attend : un refus la rend donc seul. Pas encore
     * partie, elle quitte la file, et sa copie s'efface avec les photos sans repas : son envoi a pu commencer.
     */
    override suspend fun delete(photo: AlbumPhoto) {
        if (!photo.isMine) return
        database.withTransaction {
            if (photo.isSent) {
                database.requeue(EntryKind.DELETE_PHOTO, photo.id, body = "", photo.mealId)
            } else {
                database.outbox().removeEntry(EntryKind.ADD_PHOTO, photo.id, photo.mealId)
            }
        }
        scheduler.request()
    }

    private fun MealMemory.toMealPhotos(selfId: String, pending: List<OutboxEntity>): MealPhotos {
        val deletedIds = pending.filter { it.kind == EntryKind.DELETE_PHOTO }.map { it.subjectId }.toSet()
        val received = photos.filterNot { it.id in deletedIds }.sortedBy { it.id }
            .map { AlbumPhoto(it.id, it.mealId, it.authorId, it.thumbnailUrl, it.url, isMine = it.authorId == selfId) }
        val added = pending.filter { it.kind == EntryKind.ADD_PHOTO }.map {
            val address = files.fileOf(it.subjectId).toURI().toString()
            AlbumPhoto(it.subjectId, meal.id, selfId, address, address, isMine = true, isSent = false)
        }
        val isPresent = pending.presenceOr(participants.any { it.userId == selfId })
        return MealPhotos(
            mealId = meal.id,
            placeName = placeName,
            eatenAt = meal.eatenAt.toLocalDateTime(),
            photos = received + added,
            photoRoom = photoRoom(isPresent, received.size + added.size),
            placeId = meal.placeId,
            guestIds = participants.map { it.userId }.toSet()
        )
    }
}

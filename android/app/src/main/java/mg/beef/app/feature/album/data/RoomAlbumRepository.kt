package mg.beef.app.feature.album.data

import androidx.room.withTransaction
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.database.AlbumPhotoRow
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.requeue
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.album.domain.AlbumPhoto
import mg.beef.app.feature.album.domain.AlbumRepository
import mg.beef.app.feature.meal.domain.MealRepository

class RoomAlbumRepository(
    private val database: BeefDatabase,
    private val meals: MealRepository,
    private val scheduler: SyncScheduler
) : AlbumRepository {
    private val changes = database.invalidationTracker.createFlow("photos", "meals", "places", "sync_state", "outbox")

    override fun photos(): Flow<List<AlbumPhoto>> = changes.map {
        database.withTransaction {
            val selfId = database.syncState().current()?.userId
            database.mealPages().albumPhotos().map { it.toAlbumPhoto(selfId) }
        }
    }.distinctUntilChanged()

    override suspend fun refresh(mealId: String) = meals.refresh(mealId)

    /** La photo reste dans la base, cachée tant que la demande attend : un refus la rend donc seul. */
    override suspend fun delete(photo: AlbumPhoto) {
        if (!photo.isMine) return
        database.withTransaction { database.requeue(EntryKind.DELETE_PHOTO, photo.id, body = "", photo.mealId) }
        scheduler.request()
    }
}

private fun AlbumPhotoRow.toAlbumPhoto(selfId: String?) = AlbumPhoto(
    id = id,
    mealId = mealId,
    placeName = placeName,
    eatenAt = LocalDateTime.ofInstant(Instant.ofEpochMilli(eatenAt), ZoneId.systemDefault()),
    authorId = authorId,
    thumbnail = thumbnailUrl,
    full = url,
    isMine = authorId == selfId
)

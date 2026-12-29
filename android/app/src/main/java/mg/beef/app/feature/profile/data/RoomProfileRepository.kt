package mg.beef.app.feature.profile.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.NamePayload
import mg.beef.app.core.data.api.ProfileApi
import mg.beef.app.core.data.api.TopicPayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.RefusalEntity
import mg.beef.app.core.data.database.queue
import mg.beef.app.core.data.database.requeue
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.data.photo.UPLOAD_REFUSED
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.PhotoProgress
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.profile.domain.CrewFigures
import mg.beef.app.feature.profile.domain.FavoriteDish
import mg.beef.app.feature.profile.domain.NotificationTopic
import mg.beef.app.feature.profile.domain.PersonFigures
import mg.beef.app.feature.profile.domain.PersonName
import mg.beef.app.feature.profile.domain.PhotoFrame
import mg.beef.app.feature.profile.domain.ProfileRepository

class RoomProfileRepository(
    private val database: BeefDatabase,
    private val api: ProfileApi,
    private val photos: PhotoFiles,
    private val scheduler: SyncScheduler
) : ProfileRepository {
    // Lu d'un seul bloc : un réglage envoyé quitte la file au moment où il rejoint le profil.
    override val mutedTopics: Flow<Set<NotificationTopic>?> =
        database.invalidationTracker.createFlow("profile", "outbox")
            .map { database.withTransaction { readMutedTopics() } }.distinctUntilChanged()

    override val crewFigures: Flow<CrewFigures> = database.profiles.observeCrewFigures()
        .map { CrewFigures(it.mealCount, it.dishCount, it.placeCount, it.photoCount) }.distinctUntilChanged()

    override fun figuresOf(personId: String): Flow<PersonFigures> = database.profiles.observeFigures(personId)
        .map { PersonFigures(it.mealCount, it.dishCount, it.photoCount) }.distinctUntilChanged()

    override fun favoriteDishOf(personId: String): Flow<FavoriteDish?> =
        database.profiles.observeFavoriteDish(personId, FavoriteDish.MINIMUM_TASTE)
            .map { row -> row?.let { FavoriteDish(it.name, it.placeName, it.taste, it.mealId, it.photo) } }
            .distinctUntilChanged()

    override suspend fun rename(personId: String, name: PersonName) =
        write(EntryKind.RENAME_SELF, personId, BeefJson.encodeToString(NamePayload(name.value)))

    override suspend fun changePhoto(personId: String, photoId: String, frame: PhotoFrame) {
        val kept = photos.cropSquare(photoId, frame.left, frame.top, frame.side)
        photos.delete(listOf(photoId))
        if (kept == null) {
            database.syncState().addRefusal(RefusalEntity(EntryKind.SET_SELF_PHOTO, label = "", UPLOAD_REFUSED))
        } else {
            replacePhoto(personId, EntryKind.SET_SELF_PHOTO, kept, BeefJson.encodeToString(PhotoProgress()))
        }
    }

    override suspend fun removePhoto(personId: String) =
        replacePhoto(personId, EntryKind.REMOVE_SELF_PHOTO, subjectId = personId, body = "")

    /** Le dernier choix remplace celui qui attendait, photo ou retrait. */
    private suspend fun replacePhoto(personId: String, kind: EntryKind, subjectId: String, body: String) {
        val replaced = database.withTransaction {
            val waiting = database.pending.ofKinds(listOf(EntryKind.SET_SELF_PHOTO, EntryKind.REMOVE_SELF_PHOTO))
            waiting.forEach { database.outbox().remove(it.position) }
            database.queue(kind, subjectId, body, parentId = personId)
            waiting.filter { it.kind == EntryKind.SET_SELF_PHOTO }.map { it.subjectId }
        }
        photos.delete(replaced)
        scheduler.request()
    }

    override suspend fun switchTopic(topic: NotificationTopic, isEnabled: Boolean) =
        write(EntryKind.SWITCH_TOPIC, topic.code, BeefJson.encodeToString(TopicPayload(topic.code, isEnabled)))

    override suspend fun refresh() {
        val result = api.read()
        if (result is ApiResult.Success) database.profiles.save(result.value.toRow())
    }

    /** Un nouveau choix remplace celui qui attendait. */
    private suspend fun write(kind: EntryKind, subjectId: String, body: String) {
        database.withTransaction { database.requeue(kind, subjectId, body, parentId = subjectId) }
        scheduler.request()
    }

    private suspend fun readMutedTopics(): Set<NotificationTopic>? {
        val received = database.profiles.current()?.mutedTopics ?: return null
        val codes = database.pending.ofKinds(listOf(EntryKind.SWITCH_TOPIC)).fold(received.toSet(), Set<String>::with)
        return NotificationTopic.entries.filter { it.code in codes }.toSet()
    }
}

private fun Set<String>.with(entry: OutboxEntity): Set<String> {
    val choice = BeefJson.decodeFromString<TopicPayload>(entry.body)
    return if (choice.isEnabled) minus(choice.topic) else plus(choice.topic)
}

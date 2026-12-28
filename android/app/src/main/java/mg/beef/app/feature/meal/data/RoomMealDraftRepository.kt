package mg.beef.app.feature.meal.data

import androidx.room.withTransaction
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.NewMealPayload
import mg.beef.app.core.data.api.NewParticipantPayload
import mg.beef.app.core.data.api.toWireDate
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.MealDishEaterEntity
import mg.beef.app.core.data.database.MealDraftEntity
import mg.beef.app.core.data.database.MealEntity
import mg.beef.app.core.data.database.MealParticipantEntity
import mg.beef.app.core.data.database.MealRows
import mg.beef.app.core.data.database.queue
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealDraftRepository

class RoomMealDraftRepository(
    private val database: BeefDatabase,
    private val photos: PhotoFiles,
    private val scheduler: SyncScheduler
) : MealDraftRepository {
    private val drafts = database.mealDrafts()

    override suspend fun selfId(): String = checkNotNull(database.syncState().current()) { "Aucun compte" }.userId

    override suspend fun load(): MealDraft? = database.crews().currentId()
        ?.let { drafts.draft(it) }?.let { BeefJson.decodeFromString<MealDraft>(it.body) }

    override suspend fun save(draft: MealDraft) {
        val crewId = database.crews().currentId() ?: return
        drafts.save(MealDraftEntity(crewId, BeefJson.encodeToString(draft)))
    }

    override suspend fun discard(draft: MealDraft) {
        drafts.clear()
        photos.delete(draft.photoIds)
    }

    override suspend fun record(draft: MealDraft) {
        database.withTransaction {
            val payload = draft.toPayload()
            database.meals().replace(draft.toRows(payload))
            database.queue(EntryKind.RECORD_MEAL, draft.id, BeefJson.encodeToString(payload))
            draft.photoIds.forEach { database.queue(EntryKind.ADD_PHOTO, it, EMPTY_PROGRESS, draft.id) }
            drafts.clear()
        }
        scheduler.request()
    }

    private suspend fun MealDraft.toPayload() = NewMealPayload(
        id = id,
        placeId = checkNotNull(placeId) { "Repas sans lieu" },
        eatenAt = eatenAt.toWireDate(),
        mode = mode.code,
        proofType = checkNotNull(proof) { "Repas sans preuve" }.code,
        waitMinutes = extras.allowedFor(mode).waitMinutes,
        packagingFee = extras.allowedFor(mode).packagingFee,
        deliveryFee = extras.allowedFor(mode).deliveryFee,
        eatenAtPlaceId = extras.allowedFor(mode).spotId,
        participants = participantIds.map { NewParticipantPayload(it, database.priced(shareOf(it))) }
    )

    private suspend fun MealDraft.toRows(payload: NewMealPayload): MealRows {
        val members = database.crews().members().associateBy { it.userId }
        return MealRows(
            meal = MealEntity(
                id = id,
                authorId = authorId,
                placeId = payload.placeId,
                eatenAt = eatenAt,
                mode = payload.mode,
                proofType = payload.proofType,
                waitMinutes = payload.waitMinutes,
                packagingFee = payload.packagingFee,
                deliveryFee = payload.deliveryFee,
                eatenAtPlaceId = payload.eatenAtPlaceId,
                isRevealed = false,
                revealsAt = null
            ),
            participants = payload.participants.map { (personId, dishes) ->
                val member = members[personId]
                val fillerId = authorId.takeIf { dishes.isNotEmpty() }
                MealParticipantEntity(id, personId, member?.name.orEmpty(), member?.avatarUrl, false, fillerId)
            },
            eaters = payload.participants.flatMap { (personId, dishes) ->
                dishes.map { MealDishEaterEntity(id, it.menuItemId, personId, it.sizeLabel, it.price, taste = null) }
            },
            ratings = emptyList(),
            photos = emptyList()
        )
    }
}

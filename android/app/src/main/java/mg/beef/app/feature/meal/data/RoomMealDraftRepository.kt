package mg.beef.app.feature.meal.data

import androidx.room.withTransaction
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.MealDishPayload
import mg.beef.app.core.data.api.NewMealPayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.MealDishEaterEntity
import mg.beef.app.core.data.database.MealDishEntity
import mg.beef.app.core.data.database.MealDraftEntity
import mg.beef.app.core.data.database.MealEntity
import mg.beef.app.core.data.database.MealParticipantEntity
import mg.beef.app.core.data.database.MealRows
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealDraftRepository

/** Format du contrat : décalage en `+03:00`, sans fraction de seconde. */
private val WireDate = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssxxx")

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
            queue(EntryKind.RECORD_MEAL, draft.id, BeefJson.encodeToString(payload), parentId = null)
            draft.photoIds.forEach { queue(EntryKind.ADD_PHOTO, it, EMPTY_PROGRESS, draft.id) }
            drafts.clear()
        }
        scheduler.request()
    }

    private suspend fun queue(kind: EntryKind, id: String, body: String, parentId: String?) =
        database.outbox().add(OutboxEntity(database.crews().currentId(), kind, id, body, parentId))

    private suspend fun MealDraft.toPayload() = NewMealPayload(
        id = id,
        placeId = checkNotNull(placeId) { "Repas sans lieu" },
        eatenAt = Instant.ofEpochMilli(eatenAt).atZone(ZoneId.systemDefault()).format(WireDate),
        mode = mode.code,
        proofType = checkNotNull(proof) { "Repas sans preuve" }.code,
        waitMinutes = extras.allowedFor(mode).waitMinutes,
        packagingFee = extras.allowedFor(mode).packagingFee,
        deliveryFee = extras.allowedFor(mode).deliveryFee,
        eatenAtPlaceId = extras.allowedFor(mode).spotId,
        participantIds = participantIds.toList(),
        dishes = dishes.map {
            MealDishPayload(it.dishId, it.sizeLabel, priceOf(it.dishId, it.sizeLabel), it.eaterIds.toList())
        }
    )

    /** Le prix vu au moment du repas : la carte peut changer avant l'envoi. */
    private suspend fun priceOf(dishId: String, sizeLabel: String?): Long? =
        database.menu().dish(dishId)?.sizes?.find { it.label == sizeLabel }?.price

    private suspend fun MealDraft.toRows(payload: NewMealPayload): MealRows {
        val members = database.crews().members().associateBy { it.userId }
        return MealRows(
            meal = MealEntity(
                id = id,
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
            participants = participantIds.map {
                MealParticipantEntity(id, it, members[it]?.name.orEmpty(), members[it]?.avatarUrl, hasRated = false)
            },
            dishes = payload.dishes.map { MealDishEntity(id, it.menuItemId, it.sizeLabel, it.price) },
            eaters = dishes.flatMap { dish ->
                dish.eaterIds.map { MealDishEaterEntity(id, dish.dishId, it, taste = null) }
            },
            ratings = emptyList(),
            photos = emptyList()
        )
    }
}

package mg.beef.app.feature.meal.data

import androidx.room.withTransaction
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.NewMealPayload
import mg.beef.app.core.data.api.NewParticipantPayload
import mg.beef.app.core.data.api.OutingMealPayload
import mg.beef.app.core.data.api.toWireDate
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.MealDishEaterEntity
import mg.beef.app.core.data.database.MealDraftEntity
import mg.beef.app.core.data.database.MealEntity
import mg.beef.app.core.data.database.MealParticipantEntity
import mg.beef.app.core.data.database.MealRows
import mg.beef.app.core.data.database.queue
import mg.beef.app.core.data.database.requeue
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealDraftRepository
import mg.beef.app.feature.meal.domain.MealPerson
import mg.beef.app.feature.meal.domain.fillPlates
import mg.beef.app.feature.order.data.currentOrderId
import mg.beef.app.feature.order.data.readOrders
import mg.beef.app.feature.order.domain.offeredAt

class RoomMealDraftRepository(
    private val database: BeefDatabase,
    private val photos: PhotoFiles,
    private val scheduler: SyncScheduler,
    private val now: () -> Long
) : MealDraftRepository {
    private val drafts = database.mealDrafts()

    override suspend fun selfId(): String = checkNotNull(database.syncState().current()) { "Aucun compte" }.userId

    override suspend fun load(orderId: String?): MealDraft? = database.withTransaction {
        val own = ownDrafts()
        if (orderId != null) {
            own[database.currentOrderId(orderId)]
        } else {
            // Une commande qu'on ne propose plus ne mène plus à son brouillon : il se reprend ici.
            val offeredIds = database.readOrders().offeredAt(now()).map { it.id }.toSet()
            own.entries.firstOrNull { it.key !in offeredIds }?.value
        }
    }

    /** Par commande, celui sans commande d'abord. Une autre personne a pu se servir de ce téléphone. */
    private suspend fun ownDrafts(): Map<String, MealDraft> {
        val crewId = database.crews().currentId() ?: return emptyMap()
        return drafts.ofCrew(crewId).associate { it.orderId to BeefJson.decodeFromString<MealDraft>(it.body) }
            .filterValues { it.authorId == selfId() }
    }

    override suspend fun save(draft: MealDraft) {
        val crewId = database.crews().currentId() ?: return
        drafts.save(MealDraftEntity(crewId, BeefJson.encodeToString(draft), keyOf(draft)))
    }

    override suspend fun discard(draft: MealDraft) {
        remove(draft)
        photos.delete(draft.photoIds)
    }

    override suspend fun record(draft: MealDraft) {
        database.withTransaction {
            val payload = draft.toPayload()
            database.meals().replace(draft.toRows(payload))
            database.queue(EntryKind.RECORD_MEAL, draft.id, BeefJson.encodeToString(payload))
            draft.photoIds.forEach { database.queue(EntryKind.ADD_PHOTO, it, EMPTY_PROGRESS, draft.id) }
            // Après le repas, à part : une sortie annulée entre-temps ne le fait pas refuser.
            draft.outingId?.let {
                val link = BeefJson.encodeToString(OutingMealPayload(draft.id))
                database.requeue(EntryKind.LINK_OUTING_MEAL, it, link, it)
            }
            remove(draft)
        }
        scheduler.request()
    }

    private suspend fun remove(draft: MealDraft) {
        database.crews().currentId()?.let { drafts.remove(it, keyOf(draft)) }
    }

    /** La commande a pu être réunie à une autre pendant la saisie. */
    private suspend fun keyOf(draft: MealDraft): String = draft.orderId?.let { database.currentOrderId(it) }.orEmpty()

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
        participants = participantIds.map { NewParticipantPayload(it, database.priced(shareOf(it))) },
        orderId = orderId?.let { database.currentOrderId(it) }
    )

    private suspend fun MealDraft.toRows(payload: NewMealPayload): MealRows {
        val members = database.crews().members().associateBy { it.userId }
        val people = payload.participants.toPeople(authorId) { members[it]?.name.orEmpty() }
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
            participants = people.map { person ->
                val member = members[person.id]
                MealParticipantEntity(id, person.id, person.name, member?.avatarUrl, false, person.filledById)
            },
            eaters = people.flatMap { person ->
                person.dishes.map {
                    MealDishEaterEntity(id, it.id, person.id, it.sizeLabel, it.price, taste = null, it.sharedWith)
                }
            },
            ratings = emptyList(),
            photos = emptyList()
        )
    }
}

/** Les plats partagés arrivent aussi chez les autres, comme le serveur le fera. Leur nom de plat se lit dans la carte. */
private fun List<NewParticipantPayload>.toPeople(authorId: String, nameOf: (String) -> String): List<MealPerson> {
    val nobodyAte = map { MealPerson(it.id, nameOf(it.id)) }
    return filter { it.dishes.isNotEmpty() }.fold(nobodyAte) { people, (personId, dishes) ->
        val plates = dishes.map { MealDish(it.menuItemId, "", it.sizeLabel, it.price, it.sharedWith.orEmpty()) }
        people.fillPlates(personId, plates, authorId)
    }
}

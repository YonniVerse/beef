package mg.beef.app.feature.session.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.NamePayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.CrewWithMembers
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.clearReceived
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.PendingPhoto
import mg.beef.app.feature.session.domain.PendingSelf
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError

private val SelfKinds = listOf(EntryKind.RENAME_SELF, EntryKind.SET_SELF_PHOTO, EntryKind.REMOVE_SELF_PHOTO)

/** Compte et bande gardés sur le téléphone. */
class AccountStore(private val database: BeefDatabase, private val photos: PhotoFiles) {
    private val state = database.syncState()
    private val outbox = database.outbox()

    fun observe(token: Flow<String?>): Flow<Session> {
        val account = state.observe().map { it?.userId }.distinctUntilChanged()
        val changes = database.pending.observe(SelfKinds).map { it.toPendingSelf(photos) }
        return combine(token, account, database.crews().observe(), changes) { currentToken, userId, crew, pending ->
            when {
                currentToken == null -> Session.SignedOut(isExpired = userId != null)
                crew == null -> Session.WithoutCrew
                else -> Session.InCrew(crew.toCrew(userId.orEmpty()).with(pending))
            }
        }.distinctUntilChanged()
    }

    /**
     * Rend la raison d'un refus, sans rien changer : des saisies d'un autre compte attendent encore, ou il a commencé
     * une note ou un repas et la personne n'a pas accepté de les perdre avec [losesUnfinished].
     */
    suspend fun open(userId: String, crew: CrewWithMembers?, losesUnfinished: Boolean): SessionError? =
        database.withTransaction {
            val isSameUser = state.current()?.userId == userId
            if (!isSameUser) {
                if (hasPendingEntries()) return@withTransaction SessionError.OTHER_ACCOUNT_PENDING
                if (!losesUnfinished && hasUnfinishedEntry()) return@withTransaction SessionError.UNFINISHED_ENTRY
                database.forgetUnfinished()
                database.profiles.clear()
                database.skippedPlaces.clear()
                database.clearReceived()
                state.save(SyncStateEntity(userId))
            }
            database.crews().replace(crew)
            null
        }

    suspend fun currentCrewId(): String? = database.crews().currentId()

    /** Vrai si la bande a changé. Quittée ou remplacée depuis la demande, elle n'est pas touchée. */
    suspend fun updateCrew(askedId: String?, crew: CrewWithMembers?): Boolean = database.withTransaction {
        val known = database.crews().current()
        val isSame = known?.crew == crew?.crew && known?.members?.toSet() == crew?.members?.toSet()
        if (askedId == null || known?.crew?.id != askedId || isSame) return@withTransaction false
        database.crews().replace(crew)
        true
    }

    suspend fun saveCrew(crew: CrewWithMembers?) = database.crews().replace(crew)

    /** On ne voit plus les repas d'une bande qu'on a quittée. */
    suspend fun leaveCrew() = database.withTransaction {
        database.forgetUnfinished()
        database.clearReceived()
        state.saveCursor(null)
    }

    suspend fun hasPendingEntries(): Boolean = outbox.count() > 0

    /** Un repas ou une note commencés, ou une note à qui il manque un goût : ils ne sont que sur ce téléphone. */
    suspend fun hasUnfinishedEntry(): Boolean =
        outbox.count(isReady = false) + database.ratingDrafts.count() + database.mealDrafts().count() > 0

    /** Efface tout, sauf si une saisie est arrivée entre-temps : le téléphone attend alors une reconnexion. */
    suspend fun close(): Boolean = database.withTransaction {
        if (hasPendingEntries()) return@withTransaction false
        database.eraseAll()
        true
    }

    /** Le compte est supprimé : une saisie arrivée entre-temps ne pourrait plus partir. */
    suspend fun erase() = database.withTransaction {
        database.pending.clear()
        database.eraseAll()
    }
}

/** Une saisie attend, ou une autre est commencée et la personne n'accepte pas de la perdre. */
suspend fun AccountStore.refusalToLeave(losesUnfinished: Boolean): SessionError? = when {
    hasPendingEntries() -> SessionError.ENTRIES_PENDING
    !losesUnfinished && hasUnfinishedEntry() -> SessionError.UNFINISHED_ENTRY
    else -> null
}

private fun List<OutboxEntity>.toPendingSelf(photos: PhotoFiles) = PendingSelf(
    name = lastOrNull { it.kind == EntryKind.RENAME_SELF }?.typedName(),
    photo = lastOrNull { it.kind != EntryKind.RENAME_SELF }?.let { entry ->
        PendingPhoto(photos.addressOf(entry.subjectId).takeIf { entry.kind == EntryKind.SET_SELF_PHOTO })
    }
)

private fun OutboxEntity.typedName(): String = BeefJson.decodeFromString<NamePayload>(body).name

private fun CrewWithMembers.toCrew(selfId: String) = Crew(
    id = crew.id,
    name = crew.name,
    inviteCode = checkNotNull(InviteCode.parse(crew.inviteCode)) { "Code hors du format du contrat" },
    isReady = crew.isReady,
    members = members.sortedBy { it.rank }.map { CrewMember(it.userId, it.name, it.avatarUrl) },
    selfId = selfId,
    createdAt = crew.createdAt,
    creatorId = crew.creatorId
)

private suspend fun BeefDatabase.eraseAll() {
    forgetUnfinished()
    profiles.clear()
    skippedPlaces.clear()
    clearReceived()
    syncState().clearRefusals()
    mealDrafts().clearSeenReveals()
    duplicates().clearMealAliases()
    orders.clearAliases()
    syncState().clear()
}

/** La personne a été prévenue : une saisie commencée ne partira jamais seule. */
private suspend fun BeefDatabase.forgetUnfinished() {
    outbox().removeOutside(crewId = null)
    ratingDrafts.clear()
    mealDrafts().clear()
}

package mg.beef.app.feature.session.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.CrewWithMembers
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.sync.clearReceived
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.domain.SessionError

/** Compte et bande gardés sur le téléphone. */
class AccountStore(private val database: BeefDatabase) {
    private val state = database.syncState()
    private val outbox = database.outbox()

    fun observe(token: Flow<String?>): Flow<Session> {
        val account = state.observe().map { it?.userId }.distinctUntilChanged()
        return combine(token, account, database.crews().observe()) { currentToken, userId, crew ->
            when {
                currentToken == null -> Session.SignedOut(isExpired = userId != null)
                crew == null -> Session.WithoutCrew
                else -> Session.InCrew(crew.toCrew(userId.orEmpty()))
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
                forgetUnfinished()
                database.clearReceived()
                state.save(SyncStateEntity(userId))
            }
            database.crews().replace(crew)
            null
        }

    suspend fun saveCrew(crew: CrewWithMembers?) = database.crews().replace(crew)

    /** On ne voit plus les repas d'une bande qu'on a quittée. */
    suspend fun leaveCrew() = database.withTransaction {
        forgetUnfinished()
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
        forgetUnfinished()
        database.clearReceived()
        database.syncState().clearRefusals()
        database.mealDrafts().clearSeenReveals()
        database.duplicates().clearMealAliases()
        database.orders.clearAliases()
        state.clear()
        true
    }

    /** La personne a été prévenue : une saisie commencée ne partira jamais seule. */
    private suspend fun forgetUnfinished() {
        outbox.removeOutside(crewId = null)
        database.ratingDrafts.clear()
        database.mealDrafts().clear()
    }
}

private fun CrewWithMembers.toCrew(selfId: String) = Crew(
    id = crew.id,
    name = crew.name,
    inviteCode = checkNotNull(InviteCode.parse(crew.inviteCode)) { "Code hors du format du contrat" },
    isReady = crew.isReady,
    members = members.sortedBy { it.rank }.map { CrewMember(it.userId, it.name) },
    selfId = selfId
)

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

/** Compte et bande gardés sur le téléphone. */
class AccountStore(private val database: BeefDatabase) {
    private val state = database.syncState()
    private val outbox = database.outbox()

    fun observe(token: Flow<String?>): Flow<Session> {
        val hasAccount = state.observe().map { it != null }
        return combine(token, hasAccount, database.crews().observe()) { currentToken, isKnown, crew ->
            when {
                currentToken == null -> Session.SignedOut(isExpired = isKnown)
                crew == null -> Session.WithoutCrew
                else -> Session.InCrew(crew.toCrew())
            }
        }.distinctUntilChanged()
    }

    /** Rend `false`, sans rien changer, si des saisies d'un autre compte attendent encore. */
    suspend fun open(userId: String, crew: CrewWithMembers?): Boolean = database.withTransaction {
        val isSameUser = state.current()?.userId == userId
        if (!isSameUser) {
            if (outbox.count() > 0) return@withTransaction false
            database.clearReceived()
            state.save(SyncStateEntity(userId))
        }
        database.crews().replace(crew)
        true
    }

    suspend fun saveCrew(crew: CrewWithMembers?) = database.crews().replace(crew)

    suspend fun hasPendingEntries(): Boolean = outbox.count() > 0

    /** Efface tout, sauf si une saisie est arrivée entre-temps : le téléphone attend alors une reconnexion. */
    suspend fun close(): Boolean = database.withTransaction {
        if (hasPendingEntries()) return@withTransaction false
        database.clearReceived()
        database.refusals().clear()
        state.clear()
        true
    }
}

private fun CrewWithMembers.toCrew() = Crew(
    id = crew.id,
    name = crew.name,
    inviteCode = checkNotNull(InviteCode.parse(crew.inviteCode)) { "Code hors du format du contrat" },
    isReady = crew.isReady,
    members = members.sortedBy { it.rank }.map { CrewMember(it.userId, it.name) }
)

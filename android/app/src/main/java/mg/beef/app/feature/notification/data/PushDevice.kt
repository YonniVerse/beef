package mg.beef.app.feature.notification.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.feature.notification.domain.DeviceScheduler
import mg.beef.app.feature.notification.domain.PushSource
import mg.beef.app.feature.session.domain.Session

/** Tient à jour, chez le serveur, le téléphone à prévenir : après la connexion et chaque entrée dans une bande. */
class PushDevice(
    private val source: PushSource,
    private val session: Flow<Session>,
    private val memory: DeviceMemory,
    private val scheduler: DeviceScheduler,
    private val send: suspend (String) -> ApiResult<Unit>
) {
    /** Suit la session tant que l'app vit. */
    suspend fun follow() = session.map { it.crewId }.distinctUntilChanged().collect { crewId ->
        when {
            crewId == null -> leave()

            !memory.isSentFor(crewId) -> {
                memory.forget()
                scheduler.request()
            }
        }
    }

    /** Fermer la session, ou quitter la bande, efface déjà ce téléphone chez le serveur. */
    private suspend fun leave() {
        val wasKnown = memory.installationId != null
        scheduler.cancel()
        memory.forget()
        if (wasKnown) source.unregister()
    }

    fun onRegistered(installationId: String) {
        if (memory.keep(installationId)) scheduler.request()
    }

    /** Obtient l'identifiant, ou l'envoie s'il est déjà là. Faux s'il faut réessayer. */
    suspend fun register(): Boolean {
        val crewId = session.first().crewId
        val id = memory.installationId
        return when {
            crewId == null -> true
            id == null -> source.register()
            else -> sendTo(crewId, id)
        }
    }

    private suspend fun sendTo(crewId: String, id: String): Boolean {
        val result = send(id)
        if (result is ApiResult.Success) memory.markSent(id, crewId)
        return result !is ApiResult.Unavailable
    }
}

private val Session.crewId: String? get() = (this as? Session.InCrew)?.crew?.id

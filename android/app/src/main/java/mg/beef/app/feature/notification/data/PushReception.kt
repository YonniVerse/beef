package mg.beef.app.feature.notification.data

import mg.beef.app.core.sync.SyncOutcome

/** Un message ne porte qu'un identifiant : on synchronise, puis on affiche. */
class PushReception(private val synchronize: suspend () -> SyncOutcome, private val show: suspend (String) -> Boolean) {
    /** Faux s'il faut réessayer. */
    suspend fun receive(id: String): Boolean {
        val outcome = synchronize()
        return show(id) || outcome != SyncOutcome.RETRY_LATER
    }
}

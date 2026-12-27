package mg.beef.app.core.sync

import kotlin.time.Duration.Companion.days
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefApi
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.OutboxKind

private const val INVALID_CURSOR = "invalid_cursor"

/** Le serveur ne demande jamais plus d'un jour : au-delà, c'est l'heure du téléphone qui a reculé. */
private val LongestPause = 1.days.inWholeMilliseconds

enum class SyncOutcome { DONE, RETRY_LATER, SIGNED_OUT }

/** Un passage : tout recevoir, puis envoyer la file dans l'ordre. */
class Synchronizer(private val api: BeefApi, private val store: SyncStore, private val now: () -> Long) {
    /** Recevoir d'abord fait voir un changement de bande avant d'envoyer quoi que ce soit en son nom. */
    suspend fun run(): SyncOutcome {
        val state = store.state() ?: return SyncOutcome.SIGNED_OUT
        val isPaused = state.pausedUntil - now() in 1..LongestPause
        return if (isPaused) SyncOutcome.RETRY_LATER else pull() ?: push() ?: SyncOutcome.DONE
    }

    /** Rend `null` quand la dernière page est gardée, sinon la raison de l'arrêt. */
    private suspend fun pull(): SyncOutcome? {
        var hasMore = true
        var stop: SyncOutcome? = null
        while (hasMore && stop == null) {
            val state = store.state() ?: return SyncOutcome.SIGNED_OUT
            when (val result = api.sync(state.cursor)) {
                is ApiResult.Success -> {
                    if (!store.apply(result.value, state)) stop = SyncOutcome.RETRY_LATER
                    hasMore = result.value.hasMore
                }

                is ApiResult.Refused -> if (result.code == INVALID_CURSOR && state.cursor != null) {
                    store.forgetCursor()
                } else {
                    stop = SyncOutcome.RETRY_LATER
                }

                is ApiResult.Unavailable -> stop = postpone(result)

                ApiResult.Unauthenticated -> stop = SyncOutcome.SIGNED_OUT
            }
        }
        return stop
    }

    /** Rend `null` quand la file est vide, sinon la raison de l'arrêt. Un refus ne bloque pas la suite. */
    private suspend fun push(): SyncOutcome? {
        var stop: SyncOutcome? = null
        while (stop == null) {
            val entry = store.nextEntry() ?: return null
            when (val result = send(entry)) {
                is ApiResult.Success -> store.onSent(entry)
                is ApiResult.Refused -> store.onRefused(entry, result.code)
                is ApiResult.Unavailable -> stop = postpone(result)
                ApiResult.Unauthenticated -> stop = SyncOutcome.SIGNED_OUT
            }
        }
        return stop
    }

    private suspend fun send(entry: OutboxEntity): ApiResult<*> = when (entry.kind) {
        OutboxKind.ADD_PLACE -> api.addPlace(entry.body)
    }

    private suspend fun postpone(result: ApiResult.Unavailable): SyncOutcome {
        result.retryAfter?.let { store.pauseUntil(now() + it.inWholeMilliseconds) }
        return SyncOutcome.RETRY_LATER
    }
}

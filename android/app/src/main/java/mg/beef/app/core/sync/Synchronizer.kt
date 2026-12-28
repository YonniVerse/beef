package mg.beef.app.core.sync

import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefApi
import mg.beef.app.core.domain.EntryKind

private const val INVALID_CURSOR = "invalid_cursor"

/** Le serveur ne demande jamais plus d'un jour : au-delà, c'est l'heure du téléphone qui a reculé. */
private val LongestPause = 1.days.inWholeMilliseconds

/** Supprimer un repas efface aussi ses photos. */
private val PhotoKinds =
    setOf(EntryKind.ADD_PHOTO, EntryKind.DELETE_MEAL, EntryKind.SET_SELF_PHOTO, EntryKind.REMOVE_SELF_PHOTO)

enum class SyncOutcome { DONE, RETRY_LATER, SIGNED_OUT }

/** Un passage : tout recevoir, puis envoyer la file dans l'ordre. */
class Synchronizer(
    private val api: BeefApi,
    private val store: SyncStore,
    private val sender: EntrySender,
    private val now: () -> Long
) {
    private val oneAtATime = Mutex()

    /** Recevoir d'abord fait voir un changement de bande avant d'envoyer quoi que ce soit en son nom. */
    suspend fun run(): SyncOutcome = oneAtATime.withLock {
        val state = store.state() ?: return SyncOutcome.SIGNED_OUT
        val isPaused = state.pausedUntil - now() in 1..LongestPause
        if (isPaused) SyncOutcome.RETRY_LATER else pull() ?: push() ?: SyncOutcome.DONE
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

    /**
     * Rend `null` quand la file est vide, sinon la raison de l'arrêt. Un refus ne bloque pas la suite, ni ce qui dépend
     * du service de photos : le repas et la note comptent davantage.
     */
    private suspend fun push(): SyncOutcome? {
        var stop: SyncOutcome? = null
        var isSomethingLeft = false
        var lastPosition = 0L
        while (stop == null) {
            val entry = store.nextEntry(lastPosition) ?: break
            lastPosition = entry.position
            when (val result = sender.send(entry)) {
                is ApiResult.Success -> store.onSent(entry, result.value)

                is ApiResult.Refused -> store.onRefused(entry, result)

                is ApiResult.Unavailable ->
                    if (entry.kind in PhotoKinds && result.retryAfter == null) {
                        isSomethingLeft = true
                    } else {
                        stop = postpone(result)
                    }

                ApiResult.Unauthenticated -> stop = SyncOutcome.SIGNED_OUT
            }
        }
        return stop ?: SyncOutcome.RETRY_LATER.takeIf { isSomethingLeft }
    }

    private suspend fun postpone(result: ApiResult.Unavailable): SyncOutcome {
        result.retryAfter?.let { store.pauseUntil(now() + it.inWholeMilliseconds) }
        return SyncOutcome.RETRY_LATER
    }
}

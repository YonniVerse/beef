package mg.beef.app.core.data.api

import kotlin.time.Duration

enum class Outage { OFFLINE, SERVER, THROTTLED }

sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>

    /**
     * Refus définitif : la même demande donnerait la même réponse.
     * [existingId] désigne ce que le serveur avait déjà, pour un doublon.
     */
    data class Refused(val code: String, val existingId: String? = null) : ApiResult<Nothing>

    /** Session absente ou fermée. */
    data object Unauthenticated : ApiResult<Nothing>

    /** À refaire plus tard, pas avant [retryAfter] si le serveur l'a précisé. */
    data class Unavailable(val outage: Outage, val retryAfter: Duration? = null) : ApiResult<Nothing>
}

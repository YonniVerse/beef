package mg.beef.app.feature.order.domain

import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.hours
import mg.beef.app.feature.meal.domain.MAX_WAIT_MINUTES
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealExtras
import mg.beef.app.feature.meal.domain.MealMode

private const val MINUTE_MILLIS = 60_000.0

/** Au-delà, le chrono a sans doute été oublié : la durée se demande. */
private val LongestWait = 3.hours.inWholeMilliseconds

/** Au-delà, en cours ou servie, elle n'est plus proposée. Rien n'est effacé. */
private val LongestOffer = 48.hours.inWholeMilliseconds

/**
 * Commande que la bande attend, ou dont le repas reste à noter. Arrêtée sans [stoppedAt], sa durée est inconnue.
 * [aliases] sont les départs de ce téléphone que le serveur a réunis à celui-ci.
 */
data class Order(
    val id: String,
    val authorId: String,
    /** Nul si la personne a quitté la bande. */
    val authorName: String?,
    val placeId: String,
    val placeName: String,
    val mode: MealMode,
    val startedAt: Long,
    val stoppedAt: Long? = null,
    val isStopped: Boolean = false,
    /** Lancée par moi, ou réunie à une commande lancée ici. */
    val isStartedHere: Boolean = false,
    val aliases: Set<String> = emptySet()
) {
    /** En minutes entières. Nulle si elle est inconnue, ou trop longue pour être gardée avec un repas. */
    val waitMinutes: Int?
        get() = stoppedAt?.let { ((it - startedAt) / MINUTE_MILLIS).roundToInt().coerceAtLeast(1) }
            ?.takeIf { it <= MAX_WAIT_MINUTES }

    /** L'heure du téléphone a pu reculer depuis le départ. */
    fun elapsedAt(now: Long): Long = (now - startedAt).coerceAtLeast(0)

    fun isForgotten(now: Long): Boolean = !isStopped && elapsedAt(now) > LongestWait

    fun isExpired(now: Long): Boolean = elapsedAt(now) > LongestOffer

    /** Quand ce chrono sera considéré comme oublié. */
    val forgottenAt: Long get() = startedAt + LongestWait

    val expiresAt: Long get() = startedAt + LongestOffer
}

/** Celles qu'on montre encore. */
fun List<Order>.offeredAt(now: Long): List<Order> = filterNot { it.isExpired(now) }

fun List<Order>.withId(id: String): Order? = find { it.id == id || id in it.aliases }

/** On mange quand c'est servi. Sans cette heure, celle de la commande est la seule connue. */
fun Order.toMealDraft(id: String, authorId: String) = MealDraft(
    id = id,
    authorId = authorId,
    eatenAt = stoppedAt ?: startedAt,
    placeId = placeId,
    mode = mode,
    extras = MealExtras(waitMinutes = waitMinutes),
    orderId = this.id
)

enum class OrderProblem { IN_FUTURE, SERVED_BEFORE_ORDER }

/** Ce que le serveur refuserait. [stoppedAt] est nul si la commande court encore, ou si sa durée est inconnue. */
fun findTimeProblem(startedAt: Long, stoppedAt: Long?, now: Long): OrderProblem? = when {
    startedAt > now || (stoppedAt ?: startedAt) > now -> OrderProblem.IN_FUTURE
    stoppedAt != null && stoppedAt < startedAt -> OrderProblem.SERVED_BEFORE_ORDER
    else -> null
}

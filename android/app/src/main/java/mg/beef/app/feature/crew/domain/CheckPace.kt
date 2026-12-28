package mg.beef.app.feature.crew.domain

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Trois minutes : le temps qu'un pote ouvre le message et entre le code. */
private const val QUICK_CHECKS = 36

/** Un quart d'heure de plus. */
private const val STEADY_CHECKS = QUICK_CHECKS + 45
private const val MOST_DOUBLINGS = 4
private val QuickPause = 5.seconds
private val SteadyPause = 20.seconds
private val LongestPause = 1.minutes

/** Pause avant de regarder de nouveau si quelqu'un est arrivé. [failures] : échecs de suite. */
fun pauseAfter(checks: Int, failures: Int): Duration {
    val usual = when {
        checks <= QUICK_CHECKS -> QuickPause
        checks <= STEADY_CHECKS -> SteadyPause
        else -> LongestPause
    }
    if (failures == 0) return usual
    val slowed = QuickPause * (1 shl failures.coerceAtMost(MOST_DOUBLINGS))
    return maxOf(usual, slowed).coerceAtMost(LongestPause)
}

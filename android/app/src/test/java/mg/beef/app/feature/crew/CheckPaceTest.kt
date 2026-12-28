package mg.beef.app.feature.crew

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import mg.beef.app.feature.crew.domain.pauseAfter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckPaceTest {
    /** Moment de chaque vérification réussie, en secondes depuis la première. */
    private val moments = generateSequence(0 to 0L) { (count, at) ->
        count + 1 to at + pauseAfter(count + 1, failures = 0).inWholeSeconds
    }.map { it.second }

    @Test
    fun `on regarde souvent au début, puis de moins en moins`() {
        assertEquals(5.seconds, pauseAfter(checks = 1, failures = 0))
        assertEquals(20.seconds, pauseAfter(checks = 60, failures = 0))
        assertEquals(1.minutes, pauseAfter(checks = 1_000, failures = 0))
        assertTrue("Trois minutes de suite", moments.take(37).last() == 180L)
    }

    @Test
    fun `une heure d'attente reste loin des limites du serveur`() {
        val inFirstMinute = moments.takeWhile { it < 60 }.count()
        assertTrue("$inFirstMinute par minute, 120 permises", inFirstMinute <= 12)
        assertTrue(moments.takeWhile { it < 3_600 }.count() < 150)
    }

    @Test
    fun `chaque échec de suite allonge la pause, jusqu'à une minute`() {
        val pauses = (1..6).map { pauseAfter(checks = it, failures = it).inWholeSeconds }

        assertEquals(listOf(10L, 20L, 40L, 60L, 60L, 60L), pauses)
        assertEquals("Un seul échec ne raccourcit rien", 1.minutes, pauseAfter(checks = 1_000, failures = 1))
        assertEquals(1.minutes, pauseAfter(checks = 1_000, failures = 1_000))
    }
}

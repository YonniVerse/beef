package mg.beef.app.feature.taste

import mg.beef.app.feature.taste.domain.Budget
import mg.beef.app.feature.taste.domain.PlaceRequest
import mg.beef.app.feature.taste.domain.SkippedPlace
import mg.beef.app.feature.taste.domain.TasteEngine
import mg.beef.app.feature.taste.domain.TasteMemory
import org.junit.Assert.assertEquals
import org.junit.Test

private const val HOUR = DAY / 24

/** « Pas ce soir », dans le budget comme dans le tirage. */
class SkipTest {
    private val places = listOf(place("a", dish("Riz")), place("b", dish("Riz")))
    private val memory = TasteMemory(skips = listOf(SkippedPlace("a", skippedAt = NOW, hiddenUntil = NOW + HOUR)))

    private fun order(now: Long, budget: Budget? = null) =
        TasteEngine(memory, now).suggestPlaces(places, PlaceRequest(Friends, budget)).fitting

    @Test
    fun `le lieu est caché jusqu'à l'heure dite, avec ou sans budget`() {
        listOf(null, Budget(60_000)).forEach { budget ->
            assertEquals(listOf("b"), order(NOW, budget).map { it.place.id })
            assertEquals(listOf("b"), order(NOW + HOUR - 1, budget).map { it.place.id })
            assertEquals(listOf("b", "a"), order(NOW + HOUR, budget).map { it.place.id })
        }
    }

    @Test
    fun `le malus s'efface en quatorze jours`() {
        val gaps = listOf(1, 7, 14, 20).map { days ->
            val scores = order(NOW + days * DAY).associate { it.place.id to it.score }
            scores.getValue("b") - scores.getValue("a")
        }
        assertEquals(gaps.sortedDescending(), gaps)
        assertEquals(listOf(true, true, false, false), gaps.map { it > 1e-9 })
        assertEquals("à égalité, l'ordre reçu revient", "a", order(NOW + 14 * DAY).first().place.id)
    }

    @Test
    fun `un calcul inutile s'arrête entre deux lieux`() {
        var seen = 0
        val result = runCatching {
            TasteEngine(memory, NOW + DAY).suggestPlaces(places, PlaceRequest(Friends)) {
                seen++
                error("demande changée")
            }
        }
        assertEquals(true, result.isFailure)
        assertEquals(1, seen)
    }
}

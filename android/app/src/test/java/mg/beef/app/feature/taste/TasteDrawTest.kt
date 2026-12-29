package mg.beef.app.feature.taste

import kotlin.random.Random
import mg.beef.app.feature.taste.domain.PlaceSuggestion
import mg.beef.app.feature.taste.domain.PlanTotal
import mg.beef.app.feature.taste.domain.drawByTaste
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TasteDrawTest {
    private fun suggestion(id: String, score: Double) =
        PlaceSuggestion(place(id), emptyList(), PlanTotal(0, isExact = false), score, emptyList())

    private val loved = suggestion("adoré", 1.2)
    private val fine = suggestion("correct", 0.4)
    private val disliked = suggestion("boudé", -5.0)
    private val all = listOf(loved, fine, disliked)

    @Test
    fun `les lieux qui plaisent sortent plus souvent, sans en oublier aucun`() {
        val random = Random(1)
        val drawn = List(3_000) { checkNotNull(all.drawByTaste(previousId = null, random)) }
        val counts = drawn.groupingBy { it }.eachCount()
        assertEquals(all.toSet(), counts.keys)
        assertTrue(counts.getValue(loved) > counts.getValue(fine))
        assertTrue(counts.getValue(fine) > counts.getValue(disliked))
    }

    @Test
    fun `le lieu qui vient de sortir attend son tour, sauf s'il est seul`() {
        repeat(200) { seed -> assertNotEquals(loved, all.drawByTaste("adoré", Random(seed))) }
        assertEquals(loved, listOf(loved).drawByTaste("adoré", Random(0)))
        assertNull(emptyList<PlaceSuggestion>().drawByTaste(null, Random(0)))
    }

    @Test
    fun `le même hasard donne le même lieu`() {
        repeat(20) { seed -> assertEquals(all.drawByTaste(null, Random(seed)), all.drawByTaste(null, Random(seed))) }
    }
}

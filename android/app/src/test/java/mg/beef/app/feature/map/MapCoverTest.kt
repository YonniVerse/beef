package mg.beef.app.feature.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import mg.beef.app.feature.map.ui.MapCover
import mg.beef.app.feature.map.ui.TouchReach
import mg.beef.app.feature.map.ui.touchedAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PIN = 80f

class MapCoverTest {
    private val map = Size(400f, 800f)
    private val cover = MapCover(top = 100, bottom = 200)
    private val reach = TouchReach(touch = 28f, sameSpot = 18f)

    private fun touchedAt(x: Float, vararg places: Pair<String, Float>) =
        places.toList().touchedAt(Offset(x, 0f), reach) { (_, at) -> Offset(at, 0f) }.map { it.first }

    @Test
    fun `le centre utile est au milieu de ce qui reste visible`() {
        assertEquals(Offset(200f, 350f), cover.centerOf(map.width, map.height))
        assertEquals(Offset(300f, 350f), cover.copy(left = 200).centerOf(map.width, map.height))
    }

    @Test
    fun `un lieu visible ne demande pas de bouger le plan, un lieu caché si`() {
        fun isShown(x: Float, y: Float) = cover.showsPin(Offset(x, y), map, PIN)

        assertTrue(isShown(200f, 350f))
        assertFalse("Sous la fiche", isShown(200f, 620f))
        assertFalse("Son nom serait sous la fiche", isShown(200f, 580f))
        assertFalse("Le repère serait sous la recherche", isShown(200f, 150f))
        assertFalse("Coupé par le bord", isShown(20f, 350f))
    }

    @Test
    fun `le doigt choisit le lieu le plus proche`() {
        assertEquals(listOf("près"), touchedAt(0f, "loin" to 27f, "près" to -3f))
        assertEquals(emptyList<String>(), touchedAt(0f, "ailleurs" to 29f))
    }

    @Test
    fun `les lieux qu'un doigt ne sépare pas viennent ensemble, le plus proche d'abord`() {
        assertEquals(listOf("a", "b"), touchedAt(0f, "b" to 12f, "a" to -2f, "c" to 25f))
    }
}

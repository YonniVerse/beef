package mg.beef.app.feature.map

import kotlin.math.hypot
import mg.beef.app.feature.map.domain.InkBlob
import mg.beef.app.feature.map.domain.PlanePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InkBlobTest {
    private val blob = InkBlob(listOf(listOf(PlanePoint(-10f, 0f), PlanePoint(30f, 40f), PlanePoint(0f, 5f))))

    private fun radii(fraction: Float) = blob.outline(fraction).map { hypot(it.x, it.y) }

    @Test
    fun `la tache part du point touché`() {
        assertEquals(0f, radii(0f).max(), 0f)
    }

    @Test
    fun `la tache finie dépasse le sommet le plus éloigné`() {
        assertTrue(radii(1f).min() >= 50f)
    }

    @Test
    fun `la tache grandit dans toutes les directions`() {
        assertTrue(radii(0.4f).zip(radii(0.6f)).all { (before, after) -> before < after })
    }
}

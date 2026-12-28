package mg.beef.app.feature.profile

import mg.beef.app.feature.profile.domain.PhotoFrame
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoFrameTest {
    private val start = PhotoFrame(1200, 800)

    private fun PhotoFrame.square() = Triple(left, top, side)

    @Test
    fun `le premier cadre est le plus grand carré, au milieu`() {
        assertEquals(Triple(200, 0, 800), start.square())
    }

    @Test
    fun `agrandir garde le milieu, sans dépasser quatre fois`() {
        assertEquals(Triple(400, 200, 400), start.zoomed(2f).square())
        assertEquals(200, start.zoomed(100f).side)
        assertEquals("Réduire ne découvre pas de vide", start, start.zoomed(0.1f))
    }

    @Test
    fun `déplacer suit le côté montré et s'arrête au bord`() {
        assertEquals(Triple(280, 0, 800), start.moved(0.1f, 0.5f).square())
        assertEquals(Triple(440, 160, 400), start.zoomed(2f).moved(0.1f, -0.1f).square())
        assertEquals(Triple(0, 0, 800), start.moved(-5f, 0f).square())
        assertEquals(Triple(800, 400, 400), start.zoomed(2f).moved(5f, 5f).square())
    }

    @Test
    fun `réduire près d'un bord ramène le cadre dans la photo`() {
        assertEquals(Triple(400, 0, 800), start.zoomed(4f).moved(9f, 9f).zoomed(0.25f).square())
    }
}

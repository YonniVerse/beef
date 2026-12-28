package mg.beef.app.core.ui

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp-mdpi")
class PullPanelTest : PullPanelStage() {
    @Test
    fun `replié, seul le résumé dépasse`() {
        show()

        assertAt(PanelStop.SUMMARY, SUMMARY_TOP)
        assertFalse(screen.isShown("Pied"))
        assertFalse(screen.isShown("Ligne 1"))
    }

    @Test
    fun `à moitié, la liste et le pied se voient`() {
        show(PanelStop.HALF)

        assertAt(PanelStop.HALF, HALF_TOP)
        assertEquals(HEIGHT.toFloat(), screen.boundsOf("Pied").bottom, 1f)
        assertTrue(screen.isShown("Ligne 1"))
    }

    @Test
    fun `le panneau reste sous le doigt au pixel près`() {
        show()
        val finger = screen.press("Résumé").slide(-SLOP - 10f)
        val before = top()

        finger.slide(-37f)
        assertEquals(before - 37f, top(), 0.5f)
        finger.slide(+21f)
        assertEquals(before - 16f, top(), 0.5f)
    }

    @Test
    fun `lâché sans élan, il va à l'arrêt le plus proche`() {
        show()
        screen.press("Résumé").slide(-SLOP - 250f, steps = 10).rest(200).lift()
        screen.settle()
        assertAt(PanelStop.HALF, HALF_TOP)

        screen.press("Résumé").slide(+SLOP + 100f, steps = 10).rest(200).lift()
        screen.settle()
        assertAt(PanelStop.HALF, HALF_TOP)
    }

    @Test
    fun `une pichenette va à l'arrêt suivant dans son sens`() {
        show()
        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).lift()
        screen.settle()
        assertAt(PanelStop.HALF, HALF_TOP)

        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).lift()
        screen.settle()
        assertAt(PanelStop.FULL, 0f)

        screen.press("Résumé").slide(+SLOP + 40f, steps = 3).lift()
        screen.settle()
        assertAt(PanelStop.HALF, HALF_TOP)
    }

    @Test
    fun `replié, il résiste vers le bas et revient`() {
        show()
        val finger = screen.press("Résumé").slide(+SLOP + 80f, steps = 8)
        assertEquals(SUMMARY_TOP + 20f, top(), 1.5f)

        // Le doigt qui remonte rend d'abord ce que la résistance a pris.
        finger.slide(-80f, steps = 8)
        assertEquals(SUMMARY_TOP, top(), 1.5f)

        finger.slide(+80f, steps = 8).rest(200).lift()
        screen.settle()
        assertAt(PanelStop.SUMMARY, SUMMARY_TOP)
    }

    @Test
    fun `un doigt arrêté avant de se lever ne lance rien`() {
        show()
        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).rest(200).lift()
        screen.settle()

        assertAt(PanelStop.SUMMARY, SUMMARY_TOP)
    }

    @Test
    fun `on le rattrape en plein mouvement, puis il suit le doigt`() {
        show()
        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).lift()
        repeat(6) { screen.frame(16) }
        val caught = top()
        assertTrue("En plein mouvement : $caught", caught in HALF_TOP + 10..SUMMARY_TOP - 60)

        val finger = screen.press("Résumé").rest(16)
        val held = top()
        finger.rest(200)
        assertEquals(held, top(), 0.5f)
        finger.slide(+SLOP + 10f)
        val before = top()
        finger.slide(+30f)
        assertEquals(before + 30f, top(), 0.5f)
    }

    @Test
    fun `rattrapé puis lâché sans bouger, il finit à un arrêt`() {
        show()
        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).lift()
        repeat(6) { screen.frame(16) }
        screen.press("Résumé").rest(100).lift()
        screen.settle()

        assertTrue(top() == HALF_TOP || top() == SUMMARY_TOP || top() == 0f)
        assertTrue(state.isAtStop())
    }

    @Test
    fun `un bouton touché en plein mouvement répond`() {
        show()
        screen.press("Résumé").slide(-SLOP - 40f, steps = 3).lift()
        repeat(4) { screen.frame(16) }
        screen.tap("Ouvrir")

        assertAt(PanelStop.FULL, 0f)
    }

    @Test
    fun `le même doigt ouvre le panneau puis fait défiler la liste`() {
        show(PanelStop.HALF)
        val finger = screen.press("Ligne 4").slide(-SLOP - HALF_TOP + 20f, steps = 10)
        assertTrue(top() > 0f)
        assertTrue(screen.isShown("Ligne 1"))

        finger.slide(-120f, steps = 4)
        assertEquals(0f, top(), 0.5f)
        assertFalse(screen.isShown("Ligne 1"))

        finger.rest(200).lift()
        screen.settle()
        assertAt(PanelStop.FULL, 0f)
        assertFalse("La liste reste où on l'a laissée", screen.isShown("Ligne 1"))
    }

    @Test
    fun `lâchée avec de l'élan, la liste continue après le panneau`() {
        show(PanelStop.HALF)
        val finger = screen.press("Ligne 4").slide(-SLOP - HALF_TOP - 80f, steps = 6)
        val released = screen.boundsOf("Ligne 6").top
        finger.lift()
        screen.settle()

        assertAt(PanelStop.FULL, 0f)
        assertTrue(!screen.texts().contains("Ligne 6") || screen.boundsOf("Ligne 6").top < released - 50f)
    }

    @Test
    fun `en haut de la liste, tirer vers le bas redescend le panneau`() {
        show(PanelStop.FULL)
        val finger = screen.press("Ligne 2").slide(+SLOP + 100f, steps = 5)
        assertEquals(100f, top(), 1f)

        finger.slide(+60f, steps = 3).lift()
        screen.settle()
        assertAt(PanelStop.HALF, HALF_TOP)
    }

    @Test
    fun `une liste déjà défilée remonte d'abord, puis le panneau descend`() {
        show(PanelStop.FULL)
        screen.press("Ligne 5").slide(-SLOP - 100f, steps = 5).rest(200).lift()
        screen.settle()
        val finger = screen.press("Ligne 5").slide(+SLOP + 60f, steps = 5)
        assertEquals(0f, top(), 0.5f)

        finger.slide(+100f, steps = 5)
        assertEquals(60f, top(), 1.5f)
        finger.rest(200).lift()
        screen.settle()
        assertAt(PanelStop.FULL, 0f)
    }

    @Test
    fun `une liste trop courte pour défiler entraîne aussi le panneau`() {
        show(PanelStop.HALF, lineCount = 2)
        screen.press("Ligne 1").slide(-SLOP - 40f, steps = 3).lift()
        screen.settle()

        assertAt(PanelStop.FULL, 0f)
    }
}

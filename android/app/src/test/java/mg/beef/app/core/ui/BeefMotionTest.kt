package mg.beef.app.core.ui

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import org.junit.Assert.assertEquals
import org.junit.Test

class BeefMotionTest {
    @Test
    fun `les six ressorts et deux fondus ont les valeurs de la maquette`() {
        assertEquals(1f to 2000f, BeefMotion.press<Float>().let { it.dampingRatio to it.stiffness })
        assertEquals(0.8f to 1200f, BeefMotion.release<Float>().let { it.dampingRatio to it.stiffness })
        assertEquals(1f to 1400f, BeefMotion.state<Float>().let { it.dampingRatio to it.stiffness })
        assertEquals(1f to 320f, BeefMotion.surface<Float>().let { it.dampingRatio to it.stiffness })
        assertEquals(1f to 480f, BeefMotion.close<Float>().let { it.dampingRatio to it.stiffness })
        assertEquals(0.8f to 180f, BeefMotion.moment<Float>().let { it.dampingRatio to it.stiffness })
        assertEquals(120, BeefMotion.quick<Float>().durationMillis)
        assertEquals(200, BeefMotion.fade<Float>().durationMillis)
    }

    @Test
    fun `les trois vibrations passent par le même point`() {
        val recorded = mutableListOf<HapticFeedbackType>()
        val haptics = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                recorded += hapticFeedbackType
            }
        }

        haptics.tick()
        haptics.confirm()
        haptics.reject()

        assertEquals(
            listOf(HapticFeedbackType.SegmentTick, HapticFeedbackType.Confirm, HapticFeedbackType.Reject),
            recorded
        )
    }
}

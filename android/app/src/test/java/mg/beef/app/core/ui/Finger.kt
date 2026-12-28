package mg.beef.app.core.ui

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.ui.geometry.Offset

private const val STEP_MILLIS = 16L

/** Un doigt posé sur l'écran, qui bouge image par image. */
class Finger(private val window: View, private var at: Offset, private val frame: (Long) -> Unit) {
    private val start = SystemClock.uptimeMillis()

    init {
        send(MotionEvent.ACTION_DOWN)
    }

    /** Glisse de [distance] pixels vers le bas, ou vers le haut si elle est négative. */
    fun slide(distance: Float, steps: Int = 1): Finger = apply {
        repeat(steps) {
            at += Offset(0f, distance / steps)
            send(MotionEvent.ACTION_MOVE)
            frame(STEP_MILLIS)
        }
    }

    fun rest(millis: Long): Finger = apply { frame(millis) }

    fun lift() = send(MotionEvent.ACTION_UP)

    private fun send(action: Int) {
        val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, at.x, at.y, 0)
        window.dispatchTouchEvent(event)
        event.recycle()
    }
}

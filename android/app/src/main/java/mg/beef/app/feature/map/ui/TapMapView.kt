package mg.beef.app.feature.map.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PointF
import android.view.GestureDetector
import android.view.MotionEvent
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView

/**
 * Signale un appui dès que le doigt se lève. L'écouteur de MapLibre attend 300 ms un éventuel double appui, et perd
 * deux appuis rapides sur des lieux voisins.
 */
@SuppressLint("ViewConstructor")
class TapMapView(context: Context, options: MapLibreMapOptions) : MapView(context, options) {
    var onTap: (PointF) -> Unit = {}

    private val tapDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(event: MotionEvent): Boolean {
                onTap(PointF(event.x, event.y))
                return true
            }
        }
    ).apply { setOnDoubleTapListener(null) }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        // Dans un panneau qui défile, le geste commencé sur le plan déplace le plan.
        if (event.actionMasked == MotionEvent.ACTION_DOWN) parent?.requestDisallowInterceptTouchEvent(true)
        tapDetector.onTouchEvent(event)
        return super.dispatchTouchEvent(event)
    }
}

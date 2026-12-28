package mg.beef.app.feature.profile.domain

import kotlin.math.min
import kotlin.math.roundToInt

private const val HALF = 0.5f

/** Au-delà, le visage n'aurait plus assez de points pour rester net. */
private const val MAX_ZOOM = 4f

/** Le carré gardé d'une photo de [width] sur [height] points. À 1, [zoom] prend le plus grand carré possible. */
data class PhotoFrame(
    val width: Int,
    val height: Int,
    val zoom: Float = 1f,
    val centerX: Float = width * HALF,
    val centerY: Float = height * HALF
) {
    private val exactSide: Float get() = min(width, height) / zoom
    val side: Int get() = exactSide.roundToInt().coerceAtLeast(1)
    val left: Int get() = (centerX - exactSide * HALF).roundToInt().coerceIn(0, width - side)
    val top: Int get() = (centerY - exactSide * HALF).roundToInt().coerceIn(0, height - side)

    /** [x] et [y] sont des parts du côté : le geste suit le doigt quel que soit l'agrandissement. */
    fun moved(x: Float, y: Float): PhotoFrame =
        copy(centerX = centerX + x * exactSide, centerY = centerY + y * exactSide).inside()

    fun zoomed(factor: Float): PhotoFrame = copy(zoom = (zoom * factor).coerceIn(1f, MAX_ZOOM)).inside()

    private fun inside(): PhotoFrame {
        val margin = exactSide * HALF
        return copy(
            centerX = centerX.coerceIn(margin, width - margin),
            centerY = centerY.coerceIn(margin, height - margin)
        )
    }
}

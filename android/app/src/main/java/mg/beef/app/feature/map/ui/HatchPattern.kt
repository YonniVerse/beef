package mg.beef.app.feature.map.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.graphics.createBitmap

private const val TILE_DP = 12
private const val STROKE_DP = 4f

/** Hachures à 45 degrés, dessinées pour se raccorder d'une tuile à l'autre. */
fun createHatchPattern(color: Int, density: Float): Bitmap {
    val size = (TILE_DP * density).toInt()
    val bitmap = createBitmap(size, size)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        strokeWidth = STROKE_DP * density
    }
    val side = size.toFloat()
    // Les traits des tuiles voisines débordent dans les coins : on les dessine aussi.
    for (offset in listOf(-side, 0f, side)) {
        canvas.drawLine(offset - side, 2 * side, offset + 2 * side, -side, paint)
    }
    return bitmap
}

package mg.beef.app.feature.map.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import mg.beef.app.R
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.initialOf

private const val DIAMETER_DP = 68f
private const val RING_DP = 4f
private const val SHADOW_DP = 6f
private const val SHADOW_ALPHA = 0.28f
private const val INITIAL_SHARE = 0.45f

class PinLook(val photo: Bitmap?, val name: String, val tone: Color, val ring: Color)

/** Photo ronde du lieu choisi, ou son initiale, dans l'anneau de la couleur des fiches. */
fun createPlacePin(context: Context, look: PinLook): Bitmap {
    val density = context.resources.displayMetrics.density
    val radius = DIAMETER_DP * density / 2
    val shadow = SHADOW_DP * density
    val center = radius + shadow
    val pin = createBitmap((center * 2).toInt(), (center * 2).toInt())
    // Même densité que l'écran, sinon MapLibre agrandit l'image.
    pin.density = context.resources.displayMetrics.densityDpi
    val canvas = Canvas(pin)
    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = look.ring.toArgb()
        setShadowLayer(shadow, 0f, shadow / 2, Color.Black.copy(alpha = SHADOW_ALPHA).toArgb())
    }
    canvas.drawCircle(center, center, radius, ring)
    val inner = radius - RING_DP * density
    canvas.drawCircle(center, center, inner, fillOf(look, center, inner))
    if (look.photo == null) canvas.drawInitial(context, look.name, center, inner)
    return pin
}

private fun fillOf(look: PinLook, center: Float, radius: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    val photo = look.photo
    if (photo == null) {
        color = look.tone.toArgb()
        return@apply
    }
    val scale = 2 * radius / minOf(photo.width, photo.height)
    isFilterBitmap = true
    shader = BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
        setLocalMatrix(
            Matrix().apply {
                setScale(scale, scale)
                postTranslate(center - photo.width * scale / 2, center - photo.height * scale / 2)
            }
        )
    }
}

private fun Canvas.drawInitial(context: Context, name: String, center: Float, radius: Float) {
    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TintedPage.text.toArgb()
        typeface = ResourcesCompat.getFont(context, R.font.hanken_grotesk)
        fontVariationSettings = "'wght' 700"
        textAlign = Paint.Align.CENTER
        textSize = radius * 2 * INITIAL_SHARE
    }
    drawText(initialOf(name), center, center - (text.ascent() + text.descent()) / 2, text)
}

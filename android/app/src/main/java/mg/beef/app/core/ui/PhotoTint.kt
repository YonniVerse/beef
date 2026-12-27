package mg.beef.app.core.ui

import androidx.compose.ui.graphics.Color

/**
 * Contraste d'un texte blanc sur la couleur tirée d'une photo. Plus que le minimum de 4,5 : la marge laisse deviner la
 * photo derrière un titre sans passer sous 4,5, même si elle est blanche.
 */
const val TINT_CONTRAST = 9f

private const val RGB_CHANNELS = 3
private const val DARKENING_STEP = 0.96f
private const val NEUTRAL_WEIGHT = 0.01f

/** Une moyenne tire vers le gris : on rend à la couleur une partie de son éclat. */
private const val VIVIDNESS = 1.6f

/** Couleur moyenne des pixels ARGB, où les plus colorés comptent davantage, assez sombre pour un texte blanc. */
fun tintOf(pixels: IntArray): Color {
    var red = 0f
    var green = 0f
    var blue = 0f
    var total = 0f
    pixels.forEach { pixel ->
        val color = Color(pixel)
        val saturation = maxOf(color.red, color.green, color.blue) - minOf(color.red, color.green, color.blue)
        val weight = NEUTRAL_WEIGHT + saturation * saturation
        red += color.red * weight
        green += color.green * weight
        blue += color.blue * weight
        total += weight
    }
    return Color(red / total, green / total, blue / total).vivid().darkenedForWhiteText()
}

private fun Color.vivid(): Color {
    val gray = (red + green + blue) / RGB_CHANNELS
    fun push(channel: Float) = (gray + (channel - gray) * VIVIDNESS).coerceIn(0f, 1f)
    return Color(push(red), push(green), push(blue))
}

fun Color.darkenedForWhiteText(): Color {
    var darkened = this
    while (contrast(Color.White, darkened) < TINT_CONTRAST) {
        darkened = Color(
            red = darkened.red * DARKENING_STEP,
            green = darkened.green * DARKENING_STEP,
            blue = darkened.blue * DARKENING_STEP
        )
    }
    return darkened
}

private const val WASH_SHARE = 0.62f

/** Même teinte, plus sombre, pour le fond derrière les photos. */
fun washOf(tint: Color): Color = Color(tint.red * WASH_SHARE, tint.green * WASH_SHARE, tint.blue * WASH_SHARE)

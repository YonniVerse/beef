package mg.beef.app.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private const val GLARE = 0.05f

/** Rapport de contraste WCAG 2, de 1 à 21. */
fun contrast(first: Color, second: Color): Float {
    val lighter = maxOf(first.luminance(), second.luminance())
    val darker = minOf(first.luminance(), second.luminance())
    return (lighter + GLARE) / (darker + GLARE)
}

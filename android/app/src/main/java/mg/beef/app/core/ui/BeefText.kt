package mg.beef.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import mg.beef.app.R

private val Hanken = FontFamily(
    hanken(FontWeight.Normal),
    hanken(FontWeight.SemiBold),
    hanken(FontWeight.Bold)
)

// Une seule police variable : chaque graisse est un réglage de son axe.
@OptIn(ExperimentalTextApi::class)
private fun hanken(weight: FontWeight) = Font(
    R.font.hanken_grotesk,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

object BeefText {
    val body = TextStyle(fontFamily = Hanken, fontSize = 16.sp, lineHeight = 1.4.em)
    val small = body.copy(fontSize = 14.sp)
    val label = body.copy(fontWeight = FontWeight.SemiBold)
    val action = label.copy(fontSize = 17.sp, lineHeight = 1.2.em)
    val rating = label.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp, fontFeatureSettings = "tnum")

    val brand: TextStyle
        @Composable @ReadOnlyComposable
        get() = title(size = 64, cap = 88, tightness = -0.04)
    val placeTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = title(size = 44, cap = 60, tightness = -0.035)
    val screenTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = title(size = 34, cap = 48, tightness = -0.03)
    val sheetTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = title(size = 28, cap = 42, tightness = -0.025)
    val cardTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = title(size = 21, cap = 34, tightness = -0.015)
    val initial: TextStyle
        @Composable @ReadOnlyComposable
        get() = title(size = 56, cap = 56, tightness = 0.0)
    val tab: TextStyle
        @Composable @ReadOnlyComposable
        get() = label.copy(fontSize = cappedSize(14, 22), lineHeight = 1.15.em)
    val face: TextStyle
        @Composable @ReadOnlyComposable
        get() = label.copy(fontSize = cappedSize(14, 16), lineHeight = 1.em)

    /** Une date dans la grille du calendrier. */
    val day: TextStyle
        @Composable @ReadOnlyComposable
        get() = label.copy(fontSize = cappedSize(16, 24), lineHeight = 1.em)
    val badge: TextStyle
        @Composable @ReadOnlyComposable
        get() = label.copy(fontWeight = FontWeight.Bold, fontSize = cappedSize(13, 16), lineHeight = 1.2.em)
    val attribution: TextStyle
        @Composable @ReadOnlyComposable
        get() = body.copy(fontSize = cappedSize(12, 15))

    // Les titres sont déjà grands : ils grandissent avec le réglage du système, mais s'arrêtent à un plafond.
    @Composable
    @ReadOnlyComposable
    private fun title(size: Int, cap: Int, tightness: Double) = TextStyle(
        fontFamily = Hanken,
        fontWeight = FontWeight.Bold,
        fontSize = cappedSize(size, cap),
        lineHeight = 1.08.em,
        letterSpacing = tightness.em,
        lineBreak = LineBreak.Heading
    )

    @Composable
    @ReadOnlyComposable
    private fun cappedSize(size: Int, cap: Int) =
        with(LocalDensity.current) { minOf(size.sp.toPx(), cap.dp.toPx()).toSp() }
}

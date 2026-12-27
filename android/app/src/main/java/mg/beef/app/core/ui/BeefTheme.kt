package mg.beef.app.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ButcherPink = Color(0xFFF2AFAE)
private val NearBlackInk = Color(0xFF1F1416)

/** Encre du remplissage, la même que dans `assets/style.json`. */
val OxBlood = Color(0xFF8C1C22)

private val BeefColors = lightColorScheme(
    primary = OxBlood,
    onPrimary = ButcherPink,
    surface = ButcherPink,
    onSurface = NearBlackInk,
    background = ButcherPink,
    onBackground = NearBlackInk
)

@Composable
fun BeefTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BeefColors, content = content)
}

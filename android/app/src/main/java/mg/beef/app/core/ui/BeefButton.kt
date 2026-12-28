package mg.beef.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val ButtonShape = RoundedCornerShape(29.dp)

/** Un seul bouton [MAIN] par écran. [ON_TINT] et [QUIET_ON_TINT] servent sur une page teintée par une photo. */
enum class ButtonStyle { MAIN, QUIET, ON_TINT, QUIET_ON_TINT }

/** Le bouton garde ses couleurs pendant l'attente : c'est son texte qui dit ce qui se passe. */
@Composable
fun BeefButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    style: ButtonStyle = ButtonStyle.MAIN
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val textColor = style.textColor()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .pressable(onClick, isEnabled, interactions)
            .background(style.background(), ButtonShape)
            // Le focus se dessine dans le bouton : ce couple-là reste lisible quel que soit le fond de l'écran.
            .then(if (isFocused) Modifier.padding(4.dp).border(3.dp, textColor, ButtonShape) else Modifier)
            .heightIn(min = 58.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(text, color = textColor, style = BeefText.action, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ButtonStyle.textColor(): Color = when (this) {
    ButtonStyle.MAIN -> ColorPair.BUTTON.foreground
    ButtonStyle.QUIET -> ColorPair.FIELD.foreground
    ButtonStyle.ON_TINT -> TintedPage.buttonText
    ButtonStyle.QUIET_ON_TINT -> TintedPage.text
}

@Composable
private fun ButtonStyle.background(): Color = when (this) {
    ButtonStyle.MAIN -> ColorPair.BUTTON.background
    ButtonStyle.QUIET -> ColorPair.FIELD.background
    ButtonStyle.ON_TINT -> TintedPage.button
    ButtonStyle.QUIET_ON_TINT -> TintedPage.selectedTab
}

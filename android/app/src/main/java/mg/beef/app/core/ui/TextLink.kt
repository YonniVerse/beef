package mg.beef.app.core.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

/** Action discrète, soulignée, sous l'action principale de l'écran. */
@Composable
fun TextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    color: Color = ColorPair.BODY.foreground
) {
    Text(
        text = text,
        color = color,
        style = BeefText.label,
        textDecoration = TextDecoration.Underline,
        modifier = modifier.pressable(onClick, isEnabled).heightIn(min = 48.dp).padding(vertical = 13.dp)
    )
}

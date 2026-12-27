package mg.beef.app.core.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight

/**
 * Dit ce qui bloque et quoi faire. Pas de rouge : il est réservé à ce qui a été goûté.
 * TalkBack l'annonce dès qu'il apparaît.
 */
@Composable
fun ErrorMessage(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = ColorPair.BODY.foreground,
        style = BeefText.body,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}

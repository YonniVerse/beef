package mg.beef.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R

/** Titre d'une page encore à l'essai. En grand texte, l'étiquette passe à la ligne. */
@Composable
fun BetaTitle(text: String, modifier: Modifier = Modifier) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Text(text, Modifier.semantics { heading() }, style = BeefText.screenTitle)
        Text(
            text = stringResource(R.string.beta_label),
            modifier = Modifier
                .background(ColorPair.FIELD.background, CircleShape)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            color = ColorPair.FIELD.foreground,
            style = BeefText.label
        )
    }
}

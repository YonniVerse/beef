package mg.beef.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mg.beef.app.R

/** Valeur qu'on ajuste d'un cran à la fois. */
@Composable
fun Stepper(label: String, value: String, onLess: () -> Unit, onMore: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = BeefText.label)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(ColorPair.FIELD.background, RoundedCornerShape(27.dp))
                .padding(3.dp)
        ) {
            RoundButton(R.drawable.ic_remove, stringResource(R.string.step_less, label), onLess)
            Text(
                text = value,
                color = ColorPair.FIELD.foreground,
                style = BeefText.action,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }
            )
            RoundButton(R.drawable.ic_add, stringResource(R.string.step_more, label), onMore)
        }
    }
}

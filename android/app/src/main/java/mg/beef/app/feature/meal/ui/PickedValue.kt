package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.focusRing
import mg.beef.app.core.ui.pressable

/** Valeur choisie dans une liste, et de quoi en changer. */
@Composable
fun PickedValue(label: String, value: String?, missing: String, onPick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = BeefText.label)
        val shown = value ?: missing
        val accessible = pickDescription(label, shown, value)
        val interactions = remember { MutableInteractionSource() }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .pressable(onPick, interactions = interactions)
                .background(ColorPair.FIELD.background, RoundedCornerShape(29.dp))
                .focusRing(interactions, ColorPair.FIELD.foreground, RoundedCornerShape(29.dp))
                .heightIn(min = 58.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics {
                    contentDescription = accessible
                    role = Role.Button
                }
        ) {
            Text(
                shown,
                color = ColorPair.FIELD.foreground,
                style = BeefText.action,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                painterResource(if (value == null) R.drawable.ic_arrow_right else R.drawable.ic_edit),
                contentDescription = null,
                tint = ColorPair.FIELD.foreground
            )
        }
    }
}

@Composable
private fun pickDescription(label: String, shown: String, value: String?): String = if (value == null) {
    stringResource(R.string.record_choose_accessible, label)
} else {
    stringResource(R.string.record_change_accessible, label, shown)
}

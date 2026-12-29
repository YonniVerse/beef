package mg.beef.app.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private val KnobTravel = 20.dp
private val RowIconSize = 20.dp

/** Réglage qui s'applique tout de suite. Toute la ligne se touche. */
@Composable
fun SwitchRow(
    label: String,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    reason: String? = null,
    @DrawableRes icon: Int? = null
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .toggleable(isOn, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp)
    ) {
        icon?.let {
            Icon(
                painterResource(it),
                contentDescription = null,
                tint = ColorPair.SECONDARY.foreground,
                modifier = Modifier.size(RowIconSize)
            )
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = if (reason == null) BeefText.body else BeefText.label)
            reason?.let { Text(it, color = ColorPair.SECONDARY.foreground) }
        }
        SwitchMark(isOn)
    }
}

@Composable
private fun SwitchMark(isOn: Boolean) {
    val progress = animateFloatAsState(if (isOn) 1f else 0f, BeefMotion.state())
    val track = if (isOn) ColorPair.SELECTED.background else ColorPair.SECONDARY.foreground
    val knob = if (isOn) ColorPair.SELECTED.foreground else ColorPair.SECONDARY.background
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier.size(width = 52.dp, height = 32.dp).background(track, CircleShape).padding(3.dp)
    ) {
        Box(
            Modifier
                .size(26.dp)
                .graphicsLayer { translationX = progress.value * KnobTravel.toPx() }
                .background(knob, CircleShape)
        )
    }
}

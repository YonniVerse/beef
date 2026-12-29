package mg.beef.app.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val SECTION_TOP_PADDING = 28.dp

/** Action d'une section, écrite en face de son titre. */
class SectionAction(@StringRes val label: Int, val onClick: () -> Unit)

/** Partie d'une page, sous son titre. */
@Composable
fun Section(
    title: String,
    modifier: Modifier = Modifier,
    topPadding: Dp = SECTION_TOP_PADDING,
    action: SectionAction? = null,
    content: @Composable () -> Unit
) {
    Column(modifier.fillMaxWidth().padding(top = topPadding)) {
        Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f).semantics { heading() }, style = BeefText.cardTitle)
            action?.let {
                Text(
                    text = stringResource(it.label),
                    modifier = Modifier.pressable(it.onClick).heightIn(min = 48.dp).padding(start = 16.dp, top = 13.dp),
                    style = BeefText.label
                )
            }
        }
        content()
    }
}

@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, color = ColorPair.PROGRESS.background)
}

/** Ligne d'une liste qui ouvre une page ou lance une action. [value] se lit au bout de la ligne. */
@Composable
fun LinkRow(
    title: String,
    onOpen: () -> Unit,
    detail: String? = null,
    value: String? = null,
    isEnabled: Boolean = true,
    color: Color = ColorPair.BODY.foreground
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isEnabled, role = Role.Button, onClick = onOpen)
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = color, style = BeefText.label)
            detail?.let { Text(it, color = ColorPair.SECONDARY.foreground) }
        }
        value?.let { Text(it, color = ColorPair.SECONDARY.foreground) }
    }
}

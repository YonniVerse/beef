package mg.beef.app.feature.menu.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.feature.menu.domain.MenuRow

private val FOLD_ICON_SIZE = 18.dp

/** Titre d'une section. Repliable, il dit en mots s'il ouvre ou referme. [showsProgress] ajoute « 3 sur 12 ». */
@Composable
fun MenuSectionRow(
    section: MenuRow.Section,
    color: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    showsProgress: Boolean = false
) {
    val name = section.name ?: stringResource(R.string.menu_section_unnamed)
    val progress = section.progress.takeIf { showsProgress }
    val clickable = if (section.isFoldable) Modifier.clickable(role = Role.Button, onClick = onToggle) else Modifier
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(clickable)
            .semantics { heading() }
            .heightIn(min = 56.dp)
            .padding(top = 14.dp, bottom = 8.dp)
    ) {
        Text(
            text = progress?.let {
                stringResource(R.string.menu_section_progress, name, it.tastedCount, it.countedCount)
            } ?: name,
            color = color,
            style = BeefText.cardTitle,
            modifier = Modifier.weight(1f)
        )
        if (section.isFoldable) {
            MenuSectionToggle(section, color)
        }
    }
}

@Composable
private fun MenuSectionToggle(section: MenuRow.Section, color: Color) {
    val text = if (section.isOpen) {
        stringResource(R.string.menu_section_close)
    } else {
        pluralStringResource(R.plurals.menu_section_open, section.dishCount, section.dishCount)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = color, style = BeefText.label)
        Icon(
            painterResource(if (section.isOpen) R.drawable.ic_arrow_up else R.drawable.ic_arrow_down),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(FOLD_ICON_SIZE)
        )
    }
}

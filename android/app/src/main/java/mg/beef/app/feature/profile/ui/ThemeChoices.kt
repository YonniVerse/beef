package mg.beef.app.feature.profile.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.ChoiceLine
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.Section

private val THEME_SECTION_TOP = 28.dp
private val THEME_ICON_SIZE = 20.dp

@Composable
fun ThemeChoices(
    chosen: ThemeChoice,
    onChoose: (ThemeChoice) -> Unit,
    modifier: Modifier = Modifier,
    topPadding: Dp = THEME_SECTION_TOP
) = Section(stringResource(R.string.theme_title), modifier, topPadding = topPadding) {
    Column(Modifier.selectableGroup()) {
        ThemeChoice.entries.forEachIndexed { index, theme ->
            if (index > 0) RowDivider()
            ChoiceLine(stringResource(theme.label), theme == chosen, onSelect = { onChoose(theme) }) {
                Icon(
                    painterResource(theme.icon),
                    contentDescription = null,
                    tint = if (theme == chosen) ColorPair.BODY.foreground else ColorPair.SECONDARY.foreground,
                    modifier = Modifier.size(THEME_ICON_SIZE)
                )
            }
        }
    }
}

@get:StringRes
private val ThemeChoice.label: Int
    get() = when (this) {
        ThemeChoice.PHONE -> R.string.theme_phone
        ThemeChoice.LIGHT -> R.string.theme_light
        ThemeChoice.DARK -> R.string.theme_dark
    }

@get:DrawableRes
private val ThemeChoice.icon: Int
    get() = when (this) {
        ThemeChoice.PHONE -> R.drawable.ic_smartphone
        ThemeChoice.LIGHT -> R.drawable.ic_sun
        ThemeChoice.DARK -> R.drawable.ic_moon
    }

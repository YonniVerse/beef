package mg.beef.app.feature.profile.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.ChoiceLine
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.Section

@Composable
fun ThemeChoices(chosen: ThemeChoice, onChoose: (ThemeChoice) -> Unit, modifier: Modifier = Modifier) =
    Section(stringResource(R.string.theme_title), modifier) {
        Column(Modifier.selectableGroup()) {
            ThemeChoice.entries.forEachIndexed { index, theme ->
                if (index > 0) RowDivider()
                ChoiceLine(stringResource(theme.label), theme == chosen, onSelect = { onChoose(theme) })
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

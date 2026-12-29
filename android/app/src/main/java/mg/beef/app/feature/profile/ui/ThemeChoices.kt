package mg.beef.app.feature.profile.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import mg.beef.app.R
import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.Segments
import mg.beef.app.core.ui.isLargeText

@Composable
fun ThemeChoices(chosen: ThemeChoice, onChoose: (ThemeChoice) -> Unit, topPadding: Dp, modifier: Modifier = Modifier) =
    Section(stringResource(R.string.theme_title), modifier, topPadding = topPadding) {
        val phone = stringResource(R.string.theme_phone_spoken)
        val isLarge = isLargeText()
        val labels = ThemeChoice.entries.map {
            // « Téléphone » ne tient pas dans un tiers de la ligne quand le texte est agrandi.
            stringResource(if (isLarge && it == ThemeChoice.PHONE) R.string.theme_phone_short else it.label)
        }
        Segments(
            labels = labels,
            selected = chosen.ordinal,
            onSelect = { onChoose(ThemeChoice.entries[it]) },
            describe = { if (ThemeChoice.entries[it] == ThemeChoice.PHONE) phone else labels[it] }
        )
    }

@get:StringRes
private val ThemeChoice.label: Int
    get() = when (this) {
        ThemeChoice.PHONE -> R.string.theme_phone
        ThemeChoice.LIGHT -> R.string.theme_light
        ThemeChoice.DARK -> R.string.theme_dark
    }

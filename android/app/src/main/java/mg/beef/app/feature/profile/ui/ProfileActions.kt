package mg.beef.app.feature.profile.ui

import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.theme.ColorTheme
import mg.beef.app.feature.profile.domain.NotificationTopic
import mg.beef.app.feature.profile.domain.PersonName

class DisplayActions(val onTheme: (ThemeChoice) -> Unit, val onColors: (ColorTheme) -> Unit)

class ProfileActions(
    val onClose: () -> Unit,
    val onRename: (PersonName) -> Unit,
    val onSwitch: (NotificationTopic, Boolean) -> Unit,
    val display: DisplayActions,
    val onOpenCrew: () -> Unit,
    val onOpenCredits: () -> Unit
)

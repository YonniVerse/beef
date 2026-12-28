package mg.beef.app.feature.profile.ui

import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.theme.ColorTheme
import mg.beef.app.feature.profile.domain.NotificationTopic
import mg.beef.app.feature.profile.domain.PersonName

class ProfileActions(
    val onClose: () -> Unit,
    val onRename: (PersonName) -> Unit,
    val settings: SettingsActions,
    val onOpenCrew: () -> Unit,
    val onOpenCredits: () -> Unit
)

class SettingsActions(
    val onSwitch: (NotificationTopic, Boolean) -> Unit,
    val onTheme: (ThemeChoice) -> Unit,
    val onColors: (ColorTheme) -> Unit,
    val onCopyToGallery: (Boolean) -> Unit
)

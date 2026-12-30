package mg.beef.app.feature.profile.ui

import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.theme.ColorTheme
import mg.beef.app.feature.profile.domain.NotificationTopic
import mg.beef.app.feature.profile.domain.PersonName
import mg.beef.app.feature.profile.domain.PhotoFrame

class ProfileActions(
    val onClose: () -> Unit,
    val identity: IdentityActions,
    val settings: SettingsActions,
    val onOpenMeal: (String) -> Unit,
    val onOpenAbout: () -> Unit,
    val onOpenSettings: () -> Unit = { }
)

/** Ce que mon groupe voit de moi. [onPhoto] reçoit la photo choisie et le carré à garder. */
class IdentityActions(
    val onRename: (PersonName) -> Unit,
    val onPhoto: (photoId: String, PhotoFrame) -> Unit,
    val onRemovePhoto: () -> Unit,
    val onOpenTastes: () -> Unit = { }
)

class SettingsActions(
    val onSwitch: (NotificationTopic, Boolean) -> Unit,
    val onTheme: (ThemeChoice) -> Unit,
    val onColors: (ColorTheme) -> Unit,
    val onCopyToGallery: (Boolean) -> Unit,
    val onAllowAlerts: () -> Unit,
    val onSilence: (Boolean) -> Unit
)

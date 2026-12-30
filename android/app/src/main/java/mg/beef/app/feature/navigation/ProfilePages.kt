package mg.beef.app.feature.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import mg.beef.app.core.ui.PhotoCreditsScreen
import mg.beef.app.feature.addplace.ui.EditPlaceScreen
import mg.beef.app.feature.crew.ui.CrewExits
import mg.beef.app.feature.crew.ui.CrewPage
import mg.beef.app.feature.goal.ui.GoalActions
import mg.beef.app.feature.goal.ui.GoalsViewModel
import mg.beef.app.feature.map.ui.CrewStatus
import mg.beef.app.feature.notification.ui.AlertsViewModel
import mg.beef.app.feature.notification.ui.NotificationsViewModel
import mg.beef.app.feature.notification.ui.rememberAlertRequest
import mg.beef.app.feature.place.ui.PlaceEdits
import mg.beef.app.feature.profile.ui.IdentityActions
import mg.beef.app.feature.profile.ui.ProfileActions
import mg.beef.app.feature.profile.ui.ProfilePart
import mg.beef.app.feature.profile.ui.ProfileScreen
import mg.beef.app.feature.profile.ui.ProfileViewModel
import mg.beef.app.feature.profile.ui.SettingsActions
import mg.beef.app.feature.update.ui.AboutScreen
import mg.beef.app.feature.update.ui.LicenseScreen
import mg.beef.app.feature.update.ui.LicenseText

@Serializable
data object CrewKey : NavKey

@Serializable
data class ProfileKey(val start: ProfilePart = ProfilePart.TOP) : NavKey

@Serializable
data object NotificationsKey : NavKey

@Serializable
data object CreditsKey : NavKey

@Serializable
data object AboutKey : NavKey

@Serializable
data class LicenseKey(val license: LicenseText) : NavKey

@Serializable
data class EditPlaceKey(val placeId: String) : NavKey

/** Corrections proposées sur la page d'un lieu. */
fun MutableList<NavKey>.editsOf(placeId: String) = PlaceEdits(
    onDish = { dish -> add(DishKey(placeId, dish?.id)) },
    onPlace = { add(EditPlaceKey(placeId)) }
)

@Composable
fun rememberCrewStatus(): CrewStatus {
    val viewModel: NotificationsViewModel = viewModel(factory = NotificationsViewModel.Factory)
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val isOffline by viewModel<NetworkViewModel>(factory = NetworkViewModel.Factory).isOffline
        .collectAsStateWithLifecycle()
    return CrewStatus(notifications.orEmpty().count { !it.isRead }, isOffline)
}

/** La bande, mon profil et mes notifications. */
fun EntryProviderScope<NavKey>.profileEntries(pages: MutableList<NavKey>, latest: () -> PageContext) {
    entry<CrewKey> { key -> CrewEntry(key, pages, latest()) }
    entry<ProfileKey> { key -> ProfileEntry(key, pages, latest()) }
    entry<NotificationsKey> { key -> NotificationsEntry(key, pages, latest()) }
    entry<CreditsKey> { key -> PhotoCreditsScreen(onClose = { pages.closePage(key) }) }
    entry<AboutKey> { key ->
        AboutScreen(
            onClose = { pages.closePage(key) },
            onOpenPhotoCredits = { pages.add(CreditsKey) },
            onOpenLicense = { pages.add(LicenseKey(it)) }
        )
    }
    entry<LicenseKey> { key -> LicenseScreen(key.license, onClose = { pages.closePage(key) }) }
    entry<EditPlaceKey> { key ->
        val place = latest().find(key.placeId) ?: return@entry
        EditPlaceScreen(place, onClose = { pages.closePage(key) }, onSave = {
            latest().placeLinks.onCorrect(place, it)
            pages.closePage(key)
        })
    }
}

/** La bande et le profil se mènent l'un à l'autre : la page déjà ouverte dessous revient, sans s'empiler. */
fun MutableList<NavKey>.turnTo(page: NavKey) {
    val opened = indexOfFirst { it::class == page::class }
    if (opened < 0) add(page) else while (lastIndex > opened) removeAt(lastIndex)
}

@Composable
private fun CrewEntry(key: CrewKey, pages: MutableList<NavKey>, context: PageContext) {
    val viewModel: GoalsViewModel = viewModel(factory = GoalsViewModel.Factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CrewPage(
        crew = context.crew,
        uiState = context.account.session,
        actions = context.account.actions,
        goals = uiState,
        places = context.knownPlaces,
        goalActions = GoalActions(viewModel::save, viewModel::remove),
        exits = CrewExits(
            onOpenProfile = { pages.turnTo(ProfileKey()) },
            onOpenAlbum = {
                pages.closePage(key)
                context.account.onOpenAlbum()
            }
        ),
        onClose = { pages.closePage(key) }
    )
}

@Composable
private fun ProfileEntry(key: ProfileKey, pages: MutableList<NavKey>, context: PageContext) {
    val viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.factory(context.crew.selfId))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val alerts: AlertsViewModel = viewModel(factory = AlertsViewModel.Factory)
    val alertState by alerts.state.collectAsStateWithLifecycle()
    val isSilent by alerts.isSilent.collectAsStateWithLifecycle()
    val actions = ProfileActions(
        onClose = { pages.closePage(key) },
        identity = IdentityActions(
            viewModel::rename,
            viewModel::changePhoto,
            viewModel::removePhoto,
            onOpenTastes = { pages.add(TastesKey) }
        ),
        settings = SettingsActions(
            viewModel::switchTopic,
            viewModel::chooseTheme,
            viewModel::chooseColors,
            viewModel::copyToGallery,
            onAllowAlerts = rememberAlertRequest(alerts),
            onSilence = alerts::silence
        ),
        onOpenMeal = { pages.add(MealKey(it)) },
        onOpenAbout = { pages.turnTo(AboutKey) },
        onOpenSettings = { pages.add(ProfileKey(ProfilePart.SETTINGS)) }
    )
    ProfileScreen(
        context.crew,
        context.account.session,
        uiState.copy(alerts = alertState, isSilent = isSilent),
        context.account.actions,
        actions,
        key.start
    )
}

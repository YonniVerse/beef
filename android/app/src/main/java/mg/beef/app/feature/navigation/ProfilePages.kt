package mg.beef.app.feature.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import mg.beef.app.feature.notification.domain.NotificationTarget
import mg.beef.app.feature.notification.ui.NotificationActions
import mg.beef.app.feature.notification.ui.NotificationsScreen
import mg.beef.app.feature.notification.ui.NotificationsViewModel
import mg.beef.app.feature.place.ui.PlaceEdits
import mg.beef.app.feature.profile.ui.IdentityActions
import mg.beef.app.feature.profile.ui.ProfileActions
import mg.beef.app.feature.profile.ui.ProfilePart
import mg.beef.app.feature.profile.ui.ProfileScreen
import mg.beef.app.feature.profile.ui.ProfileViewModel
import mg.beef.app.feature.profile.ui.SettingsActions

@Serializable
data object CrewKey : NavKey

@Serializable
data class ProfileKey(val start: ProfilePart = ProfilePart.TOP) : NavKey

@Serializable
data object NotificationsKey : NavKey

@Serializable
data object CreditsKey : NavKey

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
    entry<EditPlaceKey> { key ->
        val place = latest().find(key.placeId) ?: return@entry
        EditPlaceScreen(place, onClose = { pages.closePage(key) }, onSave = {
            latest().placeLinks.onCorrect(place, it)
            pages.closePage(key)
        })
    }
}

/** La bande et le profil se mènent l'un à l'autre : la page déjà ouverte dessous revient, sans s'empiler. */
private fun MutableList<NavKey>.turnTo(page: NavKey) {
    val opened = indexOfFirst { it::class == page::class }
    if (opened < 0) add(page) else while (lastIndex > opened) removeAt(lastIndex)
}

@Composable
private fun CrewEntry(key: CrewKey, pages: MutableList<NavKey>, context: PageContext) {
    val viewModel: GoalsViewModel = viewModel(factory = GoalsViewModel.Factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CrewPage(
        crew = context.crew,
        uiState = context.session,
        actions = context.crewActions,
        goals = uiState,
        places = context.knownPlaces,
        goalActions = GoalActions(viewModel::save, viewModel::remove),
        exits = CrewExits(
            onOpenProfile = { pages.turnTo(ProfileKey()) },
            onOpenSettings = { pages.turnTo(ProfileKey(ProfilePart.SETTINGS)) }
        ),
        onClose = { pages.closePage(key) }
    )
}

@Composable
private fun ProfileEntry(key: ProfileKey, pages: MutableList<NavKey>, context: PageContext) {
    val viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.factory(context.crew.selfId))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = ProfileActions(
        onClose = { pages.closePage(key) },
        identity = IdentityActions(viewModel::rename, viewModel::changePhoto, viewModel::removePhoto),
        settings = SettingsActions(
            viewModel::switchTopic,
            viewModel::chooseTheme,
            viewModel::chooseColors,
            viewModel::copyToGallery
        ),
        onOpenCrew = { pages.turnTo(CrewKey) },
        onOpenCredits = { pages.turnTo(CreditsKey) }
    )
    ProfileScreen(context.crew, context.session, uiState, context.crewActions, actions, key.start)
}

@Composable
private fun NotificationsEntry(key: NotificationsKey, pages: MutableList<NavKey>, context: PageContext) {
    val viewModel: NotificationsViewModel = viewModel(factory = NotificationsViewModel.Factory)
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val now = remember(notifications) { System.currentTimeMillis() }
    val actions = NotificationActions(
        onClose = { pages.closePage(key) },
        onOpen = { notification ->
            viewModel.markRead(notification)
            when (val target = notification.target) {
                is NotificationTarget.Meal -> pages.turnTo(MealKey(target.mealId))
                NotificationTarget.Crew -> pages.turnTo(CrewKey)
                is NotificationTarget.Outing -> pages.turnTo(OutingKey(target.outingId))
                null -> Unit
            }
        },
        onReadAll = viewModel::markAllRead,
        onOpenSettings = { pages.turnTo(ProfileKey(ProfilePart.NOTIFICATIONS)) }
    )
    NotificationsScreen(notifications, context.crew, now, actions)
}

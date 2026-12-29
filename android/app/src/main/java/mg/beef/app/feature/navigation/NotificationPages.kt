package mg.beef.app.feature.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import mg.beef.app.feature.notification.domain.NotificationTarget
import mg.beef.app.feature.notification.domain.VisiblePage
import mg.beef.app.feature.notification.ui.AlertOffer
import mg.beef.app.feature.notification.ui.AlertsViewModel
import mg.beef.app.feature.notification.ui.NotificationActions
import mg.beef.app.feature.notification.ui.NotificationsScreen
import mg.beef.app.feature.notification.ui.NotificationsViewModel
import mg.beef.app.feature.notification.ui.rememberAlertRequest
import mg.beef.app.feature.profile.ui.ProfilePart

fun NavKey.toVisiblePage(): VisiblePage? = when (this) {
    is MealKey -> VisiblePage(NotificationTarget.Meal(mealId))
    is OutingKey -> VisiblePage(NotificationTarget.Outing(outingId))
    CrewKey -> VisiblePage(NotificationTarget.Crew)
    NotificationsKey -> VisiblePage(target = null, isList = true)
    else -> null
}

/** Rien à ouvrir : la liste dit au moins ce qui s'est passé. */
fun MutableList<NavKey>.openTarget(target: NotificationTarget?) {
    val page = when (target) {
        is NotificationTarget.Meal -> MealKey(target.mealId)
        is NotificationTarget.Outing -> OutingKey(target.outingId)
        NotificationTarget.Crew -> CrewKey
        null -> NotificationsKey
    }
    // Remontée plutôt que doublée, et une saisie ouverte par-dessus reste dessous.
    val opened = find { it.toVisiblePage() == page.toVisiblePage() }
    if (opened != null && opened == last()) return
    opened?.let(::remove)
    add(opened ?: page)
}

@Composable
fun NotificationsEntry(key: NotificationsKey, pages: MutableList<NavKey>, context: PageContext) {
    val viewModel: NotificationsViewModel = viewModel(factory = NotificationsViewModel.Factory)
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val now = remember(notifications) { System.currentTimeMillis() }
    val actions = NotificationActions(
        onClose = { pages.closePage(key) },
        onOpen = { notification ->
            viewModel.markRead(notification)
            notification.target?.let(pages::openTarget)
        },
        onReadAll = viewModel::markAllRead,
        onOpenSettings = { pages.turnTo(ProfileKey(ProfilePart.NOTIFICATIONS)) }
    )
    NotificationsScreen(notifications, context.crew, now, actions)
}

/** Lien entre l'app et les notifications du téléphone. [canOffer] : la question attend la fin d'une saisie. */
@Composable
fun PhoneNotices(pages: MutableList<NavKey>, alerts: AlertsViewModel, canOffer: Boolean) {
    val viewModel: NotificationsViewModel = viewModel(factory = NotificationsViewModel.Factory)
    val openedIds by viewModel.openedIds.collectAsStateWithLifecycle()
    LaunchedEffect(openedIds) { openedIds?.let { viewModel.open(it, pages::openTarget) } }
    val page = pages.last()
    LifecycleResumeEffect(page) {
        viewModel.onPageShown(page.toVisiblePage())
        onPauseOrDispose { viewModel.onPageShown(null) }
    }
    val isOffering by alerts.isOffering.collectAsStateWithLifecycle()
    val request = rememberAlertRequest(alerts)
    if (isOffering && canOffer) {
        AlertOffer(onDismiss = alerts::endOffer, onAccept = {
            alerts.endOffer()
            request()
        })
    }
}

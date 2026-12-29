package mg.beef.app.feature.notification.ui

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import mg.beef.app.R
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.NoticeDialog
import mg.beef.app.feature.notification.domain.AlertState

/** Demande l'autorisation à Android, ou ouvre ses réglages quand il ne pose plus la question. */
@Composable
fun rememberAlertRequest(viewModel: AlertsViewModel): () -> Unit {
    val context = LocalContext.current
    val request = rememberLauncherForActivityResult(RequestPermission()) { viewModel.refresh() }
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    return {
        if (viewModel.state.value == AlertState.NOT_ASKED && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            viewModel.markPrompted()
            request.launch(POST_NOTIFICATIONS)
        } else {
            val settings = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            context.startActivity(settings.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        }
    }
}

/** Dit à quoi servent les notifications avant la question d'Android. */
@Composable
fun AlertOffer(onAccept: () -> Unit, onDismiss: () -> Unit) = NoticeDialog(
    title = stringResource(R.string.alerts_offer_title),
    reason = stringResource(R.string.alerts_offer_reason),
    onDismiss = onDismiss,
    dismissText = R.string.alerts_offer_skip,
    action = DialogChoice(R.string.alerts_offer_accept, onAccept)
)

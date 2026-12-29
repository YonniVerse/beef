package mg.beef.app.feature.update.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import mg.beef.app.R
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.NoticeDialog
import mg.beef.app.feature.update.domain.Release

private const val SITE_URL = "https://yonniverse.github.io/beef/"

@Composable
fun rememberUpdateAction(viewModel: UpdateViewModel): (Release) -> Unit {
    val context = LocalContext.current
    var requested by remember { mutableStateOf(false) }
    var refused by remember { mutableStateOf(false) }
    var pendingRelease by remember { mutableStateOf<Release?>(null) }
    val canInstall = {
        context.packageManager.canRequestPackageInstalls()
    }
    val permission = rememberLauncherForActivityResult(StartActivityForResult()) {
        val release = pendingRelease
        pendingRelease = null
        if (canInstall()) release?.let(viewModel::install) else refused = true
    }
    val openPermission = {
        requested = false
        permission.launch(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
        )
    }
    if (requested) PermissionDialog(openPermission) { requested = false }
    if (refused) RefusedDialog(context) { refused = false }
    return { release ->
        if (canInstall()) {
            viewModel.install(release)
        } else {
            pendingRelease = release
            requested = true
        }
    }
}

@Composable
private fun PermissionDialog(onAllow: () -> Unit, onDismiss: () -> Unit) {
    NoticeDialog(
        title = stringResource(R.string.update_permission_title),
        reason = stringResource(R.string.update_permission_reason),
        onDismiss = onDismiss,
        dismissText = R.string.update_later,
        action = DialogChoice(R.string.update_permission_allow, onAllow)
    )
}

@Composable
private fun RefusedDialog(context: Context, onDismiss: () -> Unit) {
    NoticeDialog(
        title = stringResource(R.string.update_permission_refused_title),
        reason = stringResource(R.string.update_permission_refused_reason),
        onDismiss = onDismiss,
        dismissText = R.string.update_later,
        action = DialogChoice(R.string.update_open_site, {
            onDismiss()
            context.startActivity(Intent(Intent.ACTION_VIEW, SITE_URL.toUri()))
        })
    )
}

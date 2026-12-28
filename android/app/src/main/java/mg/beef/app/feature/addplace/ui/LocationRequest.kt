package mg.beef.app.feature.addplace.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import mg.beef.app.feature.addplace.data.LocationPermissions
import mg.beef.app.feature.addplace.data.canLocate

/** Demande l'accès à la position s'il manque, puis répond. */
@Composable
fun rememberLocationRequest(onAnswer: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val request = rememberLauncherForActivityResult(RequestMultiplePermissions()) { answers ->
        onAnswer(answers.values.any { it })
    }
    return { if (context.canLocate()) onAnswer(true) else request.launch(LocationPermissions) }
}

/** Après deux refus, Android ne pose plus la question : seuls les réglages de l'application redonnent l'accès. */
@Composable
fun rememberLocationRetry(onAnswer: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val canAsk = { LocationPermissions.any { activity?.shouldShowRequestPermissionRationale(it) == true } }
    val ask = rememberLocationRequest(onAnswer)
    return { if (context.canLocate() || canAsk()) ask() else context.openAppSettings() }
}

private fun Context.openAppSettings() =
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))

package mg.beef.app.feature.meal.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ErrorMessage

/** Limite du serveur pour un repas. */
const val MAX_PHOTOS = 20

/** Prend une photo avec l'appareil du téléphone, ou en choisit. [onAdded] reçoit les copies réduites, sans position. */
@Composable
fun PhotoButtons(onAdded: (List<String>) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isImporting by remember { mutableStateOf(false) }
    var hasFailed by remember { mutableStateOf(false) }
    val import = { uris: List<Uri> ->
        scope.launch {
            isImporting = true
            val ids = uris.mapNotNull { context.importPhoto(it) }
            hasFailed = ids.size < uris.size
            isImporting = false
            if (ids.isNotEmpty()) onAdded(ids)
        }
        Unit
    }
    val gallery =
        rememberLauncherForActivityResult(PickMultipleVisualMedia(MAX_PHOTOS)) { if (it.isNotEmpty()) import(it) }
    val camera = rememberLauncherForActivityResult(TakePicture()) { isTaken ->
        if (isTaken) import(listOf(context.captureAddress()))
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val button = Modifier.weight(1f)
            val takeText = stringResource(if (isImporting) R.string.photo_importing else R.string.photo_take)
            PhotoButton(takeText, !isImporting, button) { camera.launch(context.captureAddress()) }
            PhotoButton(stringResource(R.string.photo_choose), !isImporting, button) {
                gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
            }
        }
        if (hasFailed) ErrorMessage(stringResource(R.string.photo_unreadable))
    }
}

@Composable
private fun PhotoButton(text: String, isEnabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    BeefButton(text, onClick, modifier, isEnabled = isEnabled, style = ButtonStyle.QUIET)
}

/** Un seul fichier, au même endroit : il reste connu si Android ferme l'app pendant la prise de vue. */
private fun Context.captureFile() = File(cacheDir, "captures/capture.jpg")

private fun Context.captureAddress(): Uri {
    val file = captureFile().apply { parentFile?.mkdirs() }
    return FileProvider.getUriForFile(this, "$packageName.photos", file)
}

private suspend fun Context.importPhoto(uri: Uri): String? {
    val files = (applicationContext as BeefApplication).services.photoFiles
    val id = files.import { contentResolver.openInputStream(uri) }
    // L'original pris par l'app porte encore sa position : il ne reste pas.
    if (uri == captureAddress()) captureFile().delete()
    return id
}

package mg.beef.app.core.data.photo

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Là où l'appareil photo écrit. Un seul fichier : il reste connu si Android ferme l'app pendant la prise de vue. */
class CaptureFile(private val context: Context) {
    val file = File(context.cacheDir, "captures/capture.jpg")

    /** Adresse donnée à l'appareil photo, qui ne peut écrire nulle part ailleurs. */
    fun address(): Uri {
        file.parentFile?.mkdirs()
        return FileProvider.getUriForFile(context, "${context.packageName}.photos", file)
    }
}

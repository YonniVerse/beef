package mg.beef.app.feature.meal.data

import android.content.Context
import androidx.core.net.toUri
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mg.beef.app.core.data.photo.CaptureFile
import mg.beef.app.core.data.photo.GalleryStore
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.domain.GalleryCopies
import mg.beef.app.feature.album.domain.ExportResult
import mg.beef.app.feature.album.domain.PhotoExporter
import mg.beef.app.feature.meal.domain.PhotoImports

class DevicePhotoImports(
    private val context: Context,
    private val files: PhotoFiles,
    private val exporter: PhotoExporter,
    private val gallery: GalleryStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : PhotoImports {
    private val capture = CaptureFile(context).file
    override val galleryCopies: GalleryCopies get() = gallery.copies.value

    override suspend fun import(address: String): String? =
        files.import { context.contentResolver.openInputStream(address.toUri()) }

    override suspend fun importCapture(): String? = files.import { capture.inputStream() }

    /** L'original tel que l'appareil photo l'a écrit, comme s'il venait de l'application Photo. */
    override suspend fun copyCaptureToGallery(): Boolean {
        val original = withContext(ioDispatcher) {
            try {
                capture.readBytes()
            } catch (_: IOException) {
                // Android vide ce dossier quand la place manque : la photo de Beef, elle, est à part.
                null
            }
        }
        return original != null && exporter.export(original) == ExportResult.SAVED
    }

    override suspend fun dropCapture() {
        withContext(ioDispatcher) { capture.delete() }
    }

    override fun chooseGalleryCopies(isKept: Boolean) = gallery.choose(isKept)

    override fun addressOf(id: String) = files.fileOf(id).toURI().toString()

    override suspend fun delete(ids: Collection<String>) = files.delete(ids)
}

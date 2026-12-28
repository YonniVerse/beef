package mg.beef.app.feature.album.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore.Images.Media
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mg.beef.app.feature.album.domain.ExportResult
import mg.beef.app.feature.album.domain.PhotoExporter

private const val ALBUM_FOLDER = "Pictures/Beef"
private const val DEFAULT_TYPE = "image/jpeg"

/**
 * Range la photo dans la galerie. Jusqu'à Android 9, il faudrait une autorisation sur tous les fichiers : le partage du
 * système la range sans elle.
 */
class DevicePhotoExporter(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : PhotoExporter {
    // Un seul nom : un partage remplace le précédent au lieu de s'ajouter.
    private val sharedFile get() = File(context.cacheDir, "captures/partage")

    override suspend fun export(original: ByteArray): ExportResult = withContext(ioDispatcher) {
        val type = typeOf(original)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) save(original, type) else share(original, type)
        } catch (_: IOException) {
            // Plus de place, le plus souvent : l'écran le dit.
            ExportResult.FAILED
        }
    }

    override suspend fun clean() {
        withContext(ioDispatcher) { sharedFile.delete() }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun save(original: ByteArray, type: String): ExportResult {
        val resolver = context.contentResolver
        val row = ContentValues().apply {
            put(Media.DISPLAY_NAME, "beef-${System.currentTimeMillis()}.${extensionOf(type)}")
            put(Media.MIME_TYPE, type)
            put(Media.RELATIVE_PATH, ALBUM_FOLDER)
            // Invisible dans la galerie tant qu'elle n'est pas entière.
            put(Media.IS_PENDING, 1)
        }
        val address = resolver.insert(Media.EXTERNAL_CONTENT_URI, row)
        if (address == null || !write(original, address)) return ExportResult.FAILED
        resolver.update(address, ContentValues().apply { put(Media.IS_PENDING, 0) }, null, null)
        return ExportResult.SAVED
    }

    /** Une écriture interrompue ne laisse rien derrière elle. */
    private fun write(original: ByteArray, address: Uri): Boolean {
        var isWritten = false
        try {
            context.contentResolver.openOutputStream(address)?.use {
                it.write(original)
                isWritten = true
            }
        } finally {
            if (!isWritten) context.contentResolver.delete(address, null, null)
        }
        return isWritten
    }

    private fun share(original: ByteArray, type: String): ExportResult {
        sharedFile.apply { parentFile?.mkdirs() }.writeBytes(original)
        val name = "beef.${extensionOf(type)}"
        val address = FileProvider.getUriForFile(context, "${context.packageName}.photos", sharedFile, name)
        val chooser = Intent.createChooser(shareIntent(address, type), null)
        context.startActivity(chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return ExportResult.SHARED
    }

    private fun shareIntent(address: Uri, type: String) = Intent(Intent.ACTION_SEND)
        .setType(type)
        .putExtra(Intent.EXTRA_STREAM, address)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

    private fun typeOf(original: ByteArray): String {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(original, 0, original.size, bounds)
        return bounds.outMimeType ?: DEFAULT_TYPE
    }

    private fun extensionOf(type: String) = MimeTypeMap.getSingleton().getExtensionFromMimeType(type) ?: "jpg"
}

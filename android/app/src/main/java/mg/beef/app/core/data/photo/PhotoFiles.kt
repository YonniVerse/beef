package mg.beef.app.core.data.photo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import mg.beef.app.core.data.newId

private const val MAX_SIDE = 2048
private const val JPEG_QUALITY = 92

/** Côté d'une photo de profil, le même que chez le serveur. */
private const val FACE_SIDE = 512

/** Le temps qu'un brouillon écrive l'identifiant de sa photo, et bien plus. */
private const val ORPHAN_AGE_MILLIS = 24L * 60 * 60 * 1000

/**
 * Photos qui attendent leur envoi, dans un dossier privé de l'app. Elles y sont réécrites à partir de leurs pixels
 * seulement : position, date et modèle du téléphone restent dans l'original.
 */
class PhotoFiles(private val folder: File, private val ioDispatcher: CoroutineDispatcher) {
    fun fileOf(id: String) = File(folder, "$id.jpg")

    /** Adresse à donner pour l'afficher. */
    fun addressOf(id: String): String = fileOf(id).toURI().toString()

    /** Rend l'identifiant de la copie réduite, ou `null` si elle est illisible. [open] est appelé plusieurs fois. */
    suspend fun import(open: () -> InputStream?): String? = withContext(ioDispatcher) {
        try {
            open.decodeReduced()?.let { photo -> newId().also { write(photo, it) } }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            // L'accès donné par la galerie a expiré.
            null
        }
    }

    /** Rend une copie de ce carré de [side] points, ou `null` si la photo est illisible. L'original reste. */
    suspend fun cropSquare(id: String, left: Int, top: Int, side: Int): String? = withContext(ioDispatcher) {
        val scale = Matrix().apply { (FACE_SIDE.toFloat() / side).let { postScale(it, it) } }
        try {
            BitmapFactory.decodeFile(fileOf(id).path)?.let { photo ->
                newId().also { write(Bitmap.createBitmap(photo, left, top, side, side, scale, true), it) }
            }
        } catch (_: IOException) {
            null
        }
    }

    suspend fun delete(ids: Collection<String>) = withContext(ioDispatcher) { ids.forEach { fileOf(it).delete() } }

    /** Efface ce qu'un brouillon abandonné ou un envoi refusé a laissé. */
    suspend fun deleteOrphans(now: Long, isUsed: suspend (String) -> Boolean) = withContext(ioDispatcher) {
        folder.listFiles().orEmpty()
            .filter { now - it.lastModified() > ORPHAN_AGE_MILLIS && !isUsed(it.nameWithoutExtension) }
            .forEach { it.delete() }
    }

    private fun write(photo: Bitmap, id: String) {
        folder.mkdirs()
        // Renommé une fois complet : une coupure ne laisse pas une moitié de photo prête à partir.
        val draft = File(folder, "$id.tmp")
        draft.outputStream().use { photo.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        if (!draft.renameTo(fileOf(id))) throw IOException("Photo non gardée")
    }
}

private fun (() -> InputStream?).decodeReduced(): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    this()?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    if (longest <= 0) return null
    val rotation = this()?.use { ExifInterface(it).rotationDegrees } ?: 0
    val options = BitmapFactory.Options().apply {
        inSampleSize = (longest / MAX_SIDE).coerceAtLeast(1).takeHighestOneBit()
    }
    return this()?.use { BitmapFactory.decodeStream(it, null, options) }?.reduced(rotation)
}

private fun Bitmap.reduced(rotation: Int): Bitmap {
    val scale = (MAX_SIDE.toFloat() / maxOf(width, height)).coerceAtMost(1f)
    val change = Matrix().apply {
        postScale(scale, scale)
        postRotate(rotation.toFloat())
    }
    return Bitmap.createBitmap(this, 0, 0, width, height, change, true)
}

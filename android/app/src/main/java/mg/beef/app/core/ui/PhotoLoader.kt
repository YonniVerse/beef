package mg.beef.app.core.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.scale
import java.io.File
import java.io.IOException
import java.net.URI
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync

// Une dizaine de photos en pleine largeur : revenir en arrière ne les décode pas de nouveau.
private const val CACHE_BYTES = 48 * 1024 * 1024
private const val TINT_SAMPLE_SIZE = 24

/** Une vignette pèse seize fois moins : une grille de photos s'affiche sans charger de grandes images. */
enum class PhotoSize(val sampling: Int) { FULL(sampling = 1), MEDIUM(sampling = 2), THUMBNAIL(sampling = 4) }

class LoadedPhoto(val bitmap: Bitmap, val tint: Color)

/**
 * Charge les photos par leur adresse et garde les dernières en mémoire ; [client] les garde sur le téléphone. Une
 * adresse `file:` désigne une photo qui attend encore son envoi.
 * Une photo illisible, ou absente hors ligne, est traitée comme manquante.
 */
class PhotoLoader(private val client: OkHttpClient, private val ioDispatcher: CoroutineDispatcher) {
    private val cache = object : LruCache<String, LoadedPhoto>(CACHE_BYTES) {
        override fun sizeOf(key: String, photo: LoadedPhoto) = photo.bitmap.allocationByteCount
    }

    fun cached(url: String, size: PhotoSize = PhotoSize.FULL): LoadedPhoto? = cache[keyOf(url, size)]

    suspend fun load(url: String, size: PhotoSize = PhotoSize.FULL): LoadedPhoto? =
        cached(url, size) ?: withContext(ioDispatcher) {
            decode(url, size)?.let { LoadedPhoto(it, it.tint()) }?.also { cache.put(keyOf(url, size), it) }
        }

    /** Les octets tels que reçus, sans réduction ni nouvelle compression. Nul si la photo ne peut pas être lue. */
    suspend fun original(url: String): ByteArray? = withContext(ioDispatcher) {
        try {
            read(url).takeIf { it.isNotEmpty() }
        } catch (_: IOException) {
            null
        }
    }

    private fun keyOf(url: String, size: PhotoSize) = "$size $url"

    private suspend fun decode(url: String, size: PhotoSize): Bitmap? = try {
        val options = BitmapFactory.Options().apply { inSampleSize = size.sampling }
        val bytes = read(url)
        // Envoyée d'avance au processeur graphique, pour ne pas ralentir la première image où elle apparaît.
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.apply { prepareToDraw() }
    } catch (_: IOException) {
        null
    }

    private suspend fun read(url: String): ByteArray =
        if (url.startsWith("file:")) File(URI(url)).readBytes() else download(url)

    private suspend fun download(url: String): ByteArray =
        client.newCall(Request.Builder().url(url).build()).executeAsync()
            .use { if (it.isSuccessful) it.body.bytes() else ByteArray(0) }

    private fun Bitmap.tint(): Color {
        val sample = scale(TINT_SAMPLE_SIZE, TINT_SAMPLE_SIZE)
        val pixels = IntArray(TINT_SAMPLE_SIZE * TINT_SAMPLE_SIZE)
        sample.getPixels(pixels, 0, TINT_SAMPLE_SIZE, 0, 0, TINT_SAMPLE_SIZE, TINT_SAMPLE_SIZE)
        return tintOf(pixels)
    }
}

val LocalPhotoLoader = staticCompositionLocalOf<PhotoLoader> { error("PhotoLoader absent") }

/** Rend `null` tant que la photo se charge, ou s'il n'y en a pas. */
@Composable
fun rememberPhoto(url: String?, size: PhotoSize = PhotoSize.FULL): LoadedPhoto? {
    val loader = LocalPhotoLoader.current
    var photo by remember(url, size, loader) { mutableStateOf(url?.let { loader.cached(it, size) }) }
    LaunchedEffect(url, size, loader) {
        if (photo == null && url != null) photo = loader.load(url, size)
    }
    return photo
}

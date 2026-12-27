package mg.beef.app.core.ui

import android.content.res.AssetManager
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
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

private const val CACHE_BYTES = 24 * 1024 * 1024
private const val TINT_SAMPLE_SIZE = 24

/** Une vignette pèse seize fois moins : une liste de plats s'affiche sans charger de grandes images. */
enum class PhotoSize(val sampling: Int) { FULL(sampling = 1), THUMBNAIL(sampling = 4) }

class LoadedPhoto(val bitmap: Bitmap, val tint: Color)

/** Lit les photos embarquées et garde les dernières en mémoire. Une photo illisible est traitée comme absente. */
class PhotoLoader(private val assets: AssetManager, private val ioDispatcher: CoroutineDispatcher) {
    private val cache = object : LruCache<String, LoadedPhoto>(CACHE_BYTES) {
        override fun sizeOf(key: String, photo: LoadedPhoto) = photo.bitmap.allocationByteCount
    }

    fun cached(path: String, size: PhotoSize = PhotoSize.FULL): LoadedPhoto? = cache[keyOf(path, size)]

    suspend fun load(path: String, size: PhotoSize = PhotoSize.FULL): LoadedPhoto? =
        cached(path, size) ?: withContext(ioDispatcher) {
            decode(path, size)?.let { LoadedPhoto(it, it.tint()) }?.also { cache.put(keyOf(path, size), it) }
        }

    private fun keyOf(path: String, size: PhotoSize) = "$size $path"

    private fun decode(path: String, size: PhotoSize): Bitmap? = try {
        val options = BitmapFactory.Options().apply { inSampleSize = size.sampling }
        // Envoyée d'avance au processeur graphique, pour ne pas ralentir la première image où elle apparaît.
        assets.open(path).use { BitmapFactory.decodeStream(it, null, options) }?.apply { prepareToDraw() }
    } catch (_: IOException) {
        null
    }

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
fun rememberPhoto(path: String?, size: PhotoSize = PhotoSize.FULL): LoadedPhoto? {
    val loader = LocalPhotoLoader.current
    var photo by remember(path, size, loader) { mutableStateOf(path?.let { loader.cached(it, size) }) }
    LaunchedEffect(path, size, loader) {
        if (photo == null && path != null) photo = loader.load(path, size)
    }
    return photo
}

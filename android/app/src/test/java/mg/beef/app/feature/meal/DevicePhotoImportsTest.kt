package mg.beef.app.feature.meal

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.photo.GalleryStore
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.domain.GalleryCopies
import mg.beef.app.feature.album.domain.ExportResult
import mg.beef.app.feature.album.domain.PhotoExporter
import mg.beef.app.feature.meal.data.DevicePhotoImports
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [36])
class DevicePhotoImportsTest {
    @get:Rule
    val folder = TemporaryFolder()
    private val application: Application = RuntimeEnvironment.getApplication()
    private val files by lazy { PhotoFiles(File(folder.root, "photos"), Dispatchers.Unconfined) }
    private val exporter = KeepingExporter()
    private val imports by lazy { DevicePhotoImports(application, files, exporter, GalleryStore(application)) }
    private val capture = File(application.cacheDir, "captures/capture.jpg")

    private fun writePhoto(file: File) {
        file.parentFile?.mkdirs()
        val bitmap = Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    }

    @Test
    fun `une photo choisie est copiée dans Beef`() = runBlocking {
        val photo = folder.newFile("choisie.jpg").also(::writePhoto)

        val id = imports.import(Uri.fromFile(photo).toString())

        assertTrue(files.fileOf(checkNotNull(id)).exists())
        assertNull(imports.import(Uri.fromFile(File(folder.root, "absente.jpg")).toString()))
    }

    @Test
    fun `la galerie reçoit l'original, puis il est effacé`() = runBlocking {
        writePhoto(capture)
        val original = capture.readBytes()
        assertNotNull(imports.importCapture())
        assertTrue("Gardé tant que la question attend", capture.exists())

        assertTrue(imports.copyCaptureToGallery())
        assertArrayEquals(original, exporter.saved)
        imports.dropCapture()
        assertFalse(capture.exists())
    }

    @Test
    fun `sans original, rien n'est promis`() = runBlocking {
        assertFalse(imports.copyCaptureToGallery())
    }

    @Test
    fun `la réponse est gardée à la réouverture`() {
        assertEquals(GalleryCopies.UNDECIDED, GalleryStore(application).copies.value)
        GalleryStore(application).choose(isKept = true)
        assertEquals(GalleryCopies.KEPT, GalleryStore(application).copies.value)
        GalleryStore(application).choose(isKept = false)
        assertEquals(GalleryCopies.SKIPPED, GalleryStore(application).copies.value)
    }

    @Test
    @Config(sdk = [28])
    fun `jusqu'à Android 9, il faudrait une autorisation - rien n'est proposé`() {
        assertEquals(GalleryCopies.UNAVAILABLE, GalleryStore(application).copies.value)
    }
}

private class KeepingExporter : PhotoExporter {
    var saved = ByteArray(0)

    override suspend fun export(original: ByteArray): ExportResult {
        saved = original
        return ExportResult.SAVED
    }

    override suspend fun clean() = Unit
}

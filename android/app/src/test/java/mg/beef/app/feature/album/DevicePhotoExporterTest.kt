package mg.beef.app.feature.album

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore.Images.Media
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import mg.beef.app.feature.album.data.DevicePhotoExporter
import mg.beef.app.feature.album.domain.ExportResult
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class DevicePhotoExporterTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val resolver = shadowOf(application.contentResolver)
    private val exporter = DevicePhotoExporter(application, Dispatchers.Unconfined)
    private val original = byteArrayOf(7, 8, 9)
    private val sharedFile = File(application.cacheDir, "captures/partage")

    private fun export() = runBlocking { exporter.export(original) }

    /** Robolectric numérote les lignes insérées à partir de 1. */
    private fun writeTo(stream: OutputStream) =
        resolver.registerOutputStream(Uri.withAppendedPath(Media.EXTERNAL_CONTENT_URI, "1"), stream)

    @Test
    fun `la photo entre dans la galerie sans changer d'un octet, puis devient visible`() {
        val written = ByteArrayOutputStream()
        writeTo(written)

        assertEquals(ExportResult.SAVED, export())
        assertArrayEquals(original, written.toByteArray())
        assertEquals("Pictures/Beef", resolver.insertStatements.single().contentValues.getAsString(Media.RELATIVE_PATH))
        assertEquals(0, resolver.updateStatements.single().contentValues.getAsInteger(Media.IS_PENDING))
    }

    @Test
    fun `une écriture ratée ne laisse pas de photo vide dans la galerie`() {
        writeTo(object : OutputStream() {
            override fun write(byte: Int) = throw IOException("plein")
        })

        assertEquals(ExportResult.FAILED, export())
        assertEquals(1, resolver.deleteStatements.size)
        assertTrue(resolver.updateStatements.isEmpty())
    }

    @Test
    @Config(sdk = [28])
    fun `jusqu'à Android 9, le système partage l'original et la copie s'efface ensuite`() {
        assertEquals(ExportResult.SHARED, export())
        assertEquals(Intent.ACTION_CHOOSER, shadowOf(application).nextStartedActivity.action)
        assertArrayEquals(original, sharedFile.readBytes())

        runBlocking { exporter.clean() }
        assertFalse(sharedFile.exists())
    }
}

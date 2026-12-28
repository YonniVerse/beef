package mg.beef.app.core.data.photo

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.exifinterface.media.ExifInterface
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PhotoFilesTest {
    @get:Rule
    val folder = TemporaryFolder()
    private lateinit var files: PhotoFiles

    @Before
    fun setUp() {
        files = PhotoFiles(File(folder.root, "photos"), Dispatchers.IO)
    }

    /** Photo couchée, comme la prend un téléphone tenu debout, avec sa position. */
    private fun takePhoto(): File {
        val original = folder.newFile("original.jpg")
        val bitmap = Bitmap.createBitmap(3000, 1500, Bitmap.Config.ARGB_8888)
        original.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        ExifInterface(original).apply {
            setLatLong(-12.28, 49.29)
            setAttribute(ExifInterface.TAG_MODEL, "Pixel 3a XL")
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
        return original
    }

    @Test
    fun `la copie est droite, réduite, et ne dit ni où ni avec quel téléphone`() {
        val original = takePhoto()
        assertNotNull(ExifInterface(original).latLong)

        val id = runBlocking { files.import { original.inputStream() } }

        val copy = files.fileOf(checkNotNull(id))
        val size = BitmapFactory.decodeFile(copy.path)
        assertEquals(1024 to 2048, size.width to size.height)
        val exif = ExifInterface(copy)
        assertNull(exif.latLong)
        assertNull(exif.getAttribute(ExifInterface.TAG_MODEL))
        assertEquals(0, exif.rotationDegrees)
    }

    @Test
    fun `un fichier illisible n'est pas gardé`() {
        assertNull(runBlocking { files.import { "texte".byteInputStream() } })
        assertNull(runBlocking { files.import { null } })
    }

    @Test
    fun `seules les photos oubliées depuis un jour sont effacées`() {
        val original = takePhoto()
        val (used, forgotten) = List(2) { checkNotNull(runBlocking { files.import { original.inputStream() } }) }
        val now = System.currentTimeMillis()

        runBlocking { files.deleteOrphans(now) { false } }
        assertTrue(files.fileOf(forgotten).exists())

        runBlocking { files.deleteOrphans(now + 2 * 24 * 3_600_000L) { it == used } }
        assertTrue(files.fileOf(used).exists())
        assertFalse(files.fileOf(forgotten).exists())
    }
}

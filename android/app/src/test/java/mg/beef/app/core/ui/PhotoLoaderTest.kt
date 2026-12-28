package mg.beef.app.core.ui

import android.app.Application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class PhotoLoaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `une photo pas encore envoyée s'enregistre aussi`() = runBlocking {
        val loader = PhotoLoader(OkHttpClient(), Dispatchers.Unconfined)
        val file = folder.newFile("ici.jpg").apply { writeBytes(byteArrayOf(1, 2)) }

        assertArrayEquals(byteArrayOf(1, 2), loader.original(file.toURI().toString()))
        file.delete()
        assertNull(loader.original(file.toURI().toString()))
    }
}

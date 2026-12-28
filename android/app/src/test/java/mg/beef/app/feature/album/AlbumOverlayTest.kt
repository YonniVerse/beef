package mg.beef.app.feature.album

import android.app.Application
import androidx.compose.runtime.LaunchedEffect
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.album.domain.ExportResult
import mg.beef.app.feature.album.domain.PhotoExporter
import mg.beef.app.feature.album.ui.AlbumOverlay
import mg.beef.app.feature.album.ui.AlbumViewModel
import mg.beef.app.feature.album.ui.PhotoOpening
import mg.beef.app.feature.album.ui.rememberPhotoOpening
import mg.beef.app.feature.crew.crewWith
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp")
class AlbumOverlayTest {
    @get:Rule
    val screen = ScreenRule()
    private val album = MemoryAlbum()
    private lateinit var opening: PhotoOpening

    private fun open(id: String) {
        val viewModel = AlbumViewModel(album, NothingExported) { null }
        screen.show {
            opening = rememberPhotoOpening()
            LaunchedEffect(Unit) { opening.open(id) }
            AlbumOverlay(viewModel, crewWith("Chloé"), opening, isOnTop = true)
        }
    }

    @Test
    fun `une photo envoyée pendant qu'on la regarde reste ouverte`() {
        album.change("m2") { it + photoOf("ici", "m2").copy(isSent = false) }
        open("ici")
        assertTrue(screen.texts().toString(), "Photo 3 sur 3, en attente d'envoi, ajoutée par toi" in screen.texts())

        album.change("m2") { photos -> photos.dropLast(1) + photoOf("f9", "m2") }
        screen.settle()

        assertEquals("f9" to true, opening.photoId to opening.isOpen)
        assertTrue(screen.texts().toString(), "Photo 3 sur 3, ajoutée par toi" in screen.texts())
    }

    @Test
    fun `une photo effacée ailleurs se ferme`() {
        open("f2")
        album.change("m2") { it.dropLast(1) }
        screen.settle()

        assertFalse(opening.isOpen)
    }
}

private object NothingExported : PhotoExporter {
    override suspend fun export(original: ByteArray) = ExportResult.FAILED

    override suspend fun clean() = Unit
}

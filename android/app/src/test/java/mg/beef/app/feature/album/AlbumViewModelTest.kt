package mg.beef.app.feature.album

import java.time.LocalDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.album.domain.AlbumPhoto
import mg.beef.app.feature.album.domain.AlbumRepository
import mg.beef.app.feature.album.domain.ExportResult
import mg.beef.app.feature.album.domain.PhotoExporter
import mg.beef.app.feature.album.ui.AlbumViewModel
import mg.beef.app.feature.album.ui.ExportState
import mg.beef.app.feature.album.ui.PhotoExport
import mg.beef.app.feature.album.ui.closesOnRelease
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumViewModelTest {
    private val repository = MemoryAlbum()
    private val exporter = MemoryExporter()
    private val online = mutableMapOf<String, ByteArray>()
    private val viewModel by lazy { AlbumViewModel(repository, exporter) { online[it] } }
    private val photo get() = repository.photos.value.first()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `les photos se rangent par repas, dans l'ordre reçu`() {
        val meals = viewModel.uiState.value.meals.orEmpty().associate { meal ->
            meal.mealId to meal.photos.map { it.id }
        }
        assertEquals(listOf("m2" to listOf("f1", "f2"), "m1" to listOf("f3")), meals.toList())
    }

    @Test
    fun `l'original s'enregistre tel quel, même si son adresse avait expiré`() {
        online["https://x/f1/neuf"] = byteArrayOf(1, 2, 3)
        exporter.result.complete(ExportResult.SAVED)
        viewModel.export(photo)

        assertEquals(listOf(1, 2, 3), exporter.saved.single().map { it.toInt() })
        assertEquals(PhotoExport("f1", ExportState.SAVED), viewModel.uiState.value.export)
    }

    @Test
    fun `sans réseau ou sans place, l'échec se dit et on peut réessayer`() {
        viewModel.export(photo)
        assertEquals(ExportState.FAILED, viewModel.uiState.value.export?.state)

        online[photo.full] = byteArrayOf(1)
        exporter.result.complete(ExportResult.FAILED)
        viewModel.export(photo)
        assertEquals(ExportState.FAILED, viewModel.uiState.value.export?.state)
        assertEquals(1, exporter.saved.size)
    }

    @Test
    fun `deux appuis rapides ne font qu'une copie`() {
        online["https://x/f1"] = byteArrayOf(1)
        repeat(2) { viewModel.export(photo) }
        assertEquals(ExportState.RUNNING, viewModel.uiState.value.export?.state)

        exporter.result.complete(ExportResult.SHARED)
        assertEquals(1, exporter.saved.size)
        assertEquals(ExportState.SHARED, viewModel.uiState.value.export?.state)
    }

    @Test
    fun `l'album efface le partage précédent, et ouvrir une photo rafraîchit ses adresses`() {
        viewModel.onPhotoOpened("m2")
        assertEquals(1 to listOf("m2"), exporter.cleanCount to repository.refreshed)
    }

    @Test
    fun `la photo se ferme vers le bas, d'un geste long ou vif`() {
        fun closes(dragged: Float, velocity: Float) = closesOnRelease(dragged, velocity, distance = 110f, speed = 900f)
        assertTrue(closes(dragged = 120f, velocity = 0f))
        assertTrue(closes(dragged = 20f, velocity = 1_000f))
        assertFalse(closes(dragged = 60f, velocity = 100f))
        assertFalse("Le doigt repart vers le haut", closes(dragged = 200f, velocity = -1_000f))
        assertFalse(closes(dragged = 0f, velocity = 2_000f))
    }
}

private class MemoryAlbum : AlbumRepository {
    val photos = MutableStateFlow(listOf(photo("f1", "m2"), photo("f2", "m2"), photo("f3", "m1")))
    val refreshed = mutableListOf<String>()

    override fun photos() = photos

    override suspend fun refresh(mealId: String) {
        refreshed += mealId
        photos.update { all -> all.map { if (it.mealId == mealId) it.copy(full = "${it.full}/neuf") else it } }
    }

    override suspend fun delete(photo: AlbumPhoto) = photos.update { it - photo }

    private fun photo(id: String, mealId: String) = AlbumPhoto(
        id = id,
        mealId = mealId,
        placeName = "La Bouffe",
        eatenAt = LocalDateTime.of(2026, 12, 12, 20, 0),
        authorId = "u1",
        thumbnail = "https://x/$id/petite",
        full = "https://x/$id",
        isMine = true
    )
}

private class MemoryExporter : PhotoExporter {
    val saved = mutableListOf<ByteArray>()
    val result = CompletableDeferred<ExportResult>()
    var cleanCount = 0

    override suspend fun export(original: ByteArray): ExportResult {
        saved += original
        return result.await()
    }

    override suspend fun clean() {
        cleanCount++
    }
}

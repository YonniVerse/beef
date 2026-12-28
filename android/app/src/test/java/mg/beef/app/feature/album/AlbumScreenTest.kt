package mg.beef.app.feature.album

import android.app.Application
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.SavedStateHandle
import java.time.LocalDateTime
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.album.domain.ExportResult
import mg.beef.app.feature.album.domain.PhotoExporter
import mg.beef.app.feature.album.ui.AlbumScreen
import mg.beef.app.feature.album.ui.AlbumViewModel
import mg.beef.app.feature.album.ui.rememberPhotoOpening
import mg.beef.app.feature.meal.FakePhotoImports
import mg.beef.app.feature.meal.ui.PhotoImportViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val ADD = "Ajouter des photos"
private const val NOVEMBER = "Vendredi 20 novembre, 12\u00A0h\u00A015"
private const val ADD_HERE = "Ajouter des photos à ce repas"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp")
class AlbumScreenTest {
    @get:Rule
    val screen = ScreenRule()
    private val album = MemoryAlbum()
    private val imports = FakePhotoImports()
    private val saved = SavedStateHandle()
    private var chosen = listOf("a")
    private val eatenAt = LocalDateTime.of(2026, 10, 3, 12, 0)

    /** Le sélecteur du téléphone, qui rend aussitôt [chosen]. */
    private val registry = object : ActivityResultRegistry() {
        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?
        ) {
            dispatchResult(requestCode, chosen.map { Uri.parse(it) })
        }
    }
    private val owner = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = registry
    }

    private fun show() {
        val viewModel = AlbumViewModel(album, NoExport) { null }
        val importing = PhotoImportViewModel(saved, imports)
        screen.show {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                AlbumScreen(viewModel, rememberPhotoOpening(), imports = importing)
            }
        }
    }

    @Test
    fun `le plus d'un repas y ajoute les photos sans rien demander`() {
        album.meals.value = album.meals.value.take(1)
        show()
        screen.tap(ADD_HERE)

        assertEquals(listOf("m2" to listOf("a")), album.added)
        assertTrue(screen.texts().toString(), "1 photo en attente d'envoi" in screen.texts())
        assertTrue(screen.isDescribed("Photo 3 sur 3, en attente d'envoi"))
    }

    @Test
    fun `sans place ou sans y avoir été, rien n'est proposé`() {
        album.meals.value = album.meals.value.map { it.copy(photoRoom = 0) }
        show()

        assertFalse(screen.isDescribed(ADD_HERE))
        assertFalse(screen.isShown(ADD))
    }

    @Test
    fun `en haut, on choisit les photos puis le repas`() {
        chosen = listOf("a", "b")
        show()
        screen.tap(ADD)
        assertTrue("Rien avant le choix du repas", album.added.isEmpty())
        assertTrue(screen.texts().toString(), screen.isShown("À quel repas ?"))

        screen.tap(NOVEMBER)

        assertEquals(listOf("m1" to listOf("a", "b")), album.added)
        assertFalse(screen.isShown("À quel repas ?"))
    }

    @Test
    fun `le choix du repas attend encore après l'arrêt de l'app`() {
        show()
        screen.tap(ADD)
        show()
        screen.tap(NOVEMBER)

        assertEquals(listOf("m1" to listOf("a")), album.added)
    }

    @Test
    fun `la liste des repas reste courte, les anciens se demandent`() {
        album.meals.value = (1..9L).map { mealPhotos("m$it", "Lieu $it", eatenAt.minusDays(it)) }
        show()
        screen.tap(ADD)
        assertFalse(screen.texts().toString(), "Lieu 9" in screen.texts())

        screen.scrollToEnd()
        screen.tap("Voir des repas plus anciens")
        assertTrue(screen.texts().toString(), "Lieu 9" in screen.texts())
    }

    @Test
    fun `trop de photos se dit avec le nombre, et on garde celles qu'on veut`() {
        chosen = listOf("a", "b", "c")
        album.meals.value = listOf(album.meals.value.first().copy(photoRoom = 1))
        show()
        screen.tap(ADD)
        assertTrue(album.added.isEmpty())
        assertTrue(screen.texts().toString(), screen.isShown("Il reste 1 place"))

        screen.tap("Photo 3")
        assertTrue(screen.texts().toString(), screen.isShown("Il y a 1 photo de trop."))
        screen.tap("Photo 1")
        screen.tap("Ajouter 1 photo")

        assertEquals(listOf("m2" to listOf("c")), album.added)
        assertEquals(listOf("a", "b"), imports.deleted)
    }

    @Test
    fun `un album vide propose d'ajouter les premières photos`() {
        album.meals.value = listOf(mealPhotos("m1", "Coco Pizza", eatenAt))
        show()
        screen.tap(ADD)

        assertEquals(listOf("m1" to listOf("a")), album.added)
    }

    @Test
    fun `sans repas, l'album explique qu'une photo va avec un repas`() {
        album.meals.value = emptyList()
        show()

        assertTrue(screen.texts().toString(), screen.texts().any { "Une photo va toujours avec un repas" in it })
        assertFalse(screen.isShown(ADD))
    }

    @Test
    fun `une photo illisible se dit`() {
        imports.unreadable = setOf("a")
        show()
        screen.tap(ADD)

        assertTrue(screen.texts().toString(), screen.texts().any { "n'a pas pu être lue" in it })
    }
}

private object NoExport : PhotoExporter {
    override suspend fun export(original: ByteArray) = ExportResult.FAILED

    override suspend fun clean() = Unit
}

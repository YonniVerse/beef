package mg.beef.app.feature.meal

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.CompletableDeferred
import mg.beef.app.core.domain.GalleryCopies
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.meal.ui.ImportSource
import mg.beef.app.feature.meal.ui.PhotoButtons
import mg.beef.app.feature.meal.ui.PhotoImportViewModel
import mg.beef.app.feature.navigation.NoPageKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val QUESTION = "Garder aussi la photo dans ta galerie ?"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp")
class PhotoButtonsTest {
    @get:Rule
    val screen = ScreenRule()
    private val imports = FakePhotoImports(GalleryCopies.UNDECIDED)
    private val viewModel = PhotoImportViewModel(SavedStateHandle(), imports)
    private var room by mutableIntStateOf(1)
    private lateinit var opened: PhotoImportViewModel
    private val added = mutableListOf<String>()

    private fun show() = screen.show {
        PhotoButtons(
            room = room,
            onAdded = {
                added += it
                room -= it.size
            },
            imports = viewModel
        )
    }

    @Test
    fun `la vingtième photo est ajoutée, et la galerie se propose quand même`() {
        show()
        viewModel.importCapture()
        screen.settle()

        assertEquals(listOf("prise"), added)
        assertFalse("Plus de place", "Prendre une photo" in screen.texts())
        assertTrue(screen.isShown(QUESTION))
        screen.tap("Garder dans la galerie")
        assertEquals(1, imports.copyCount)
        assertFalse(QUESTION in screen.texts())
    }

    /** La page vit dans la pile de navigation, comme dans l'app. */
    @Composable
    private fun PageWithButtons() = NavDisplay(
        backStack = rememberNavBackStack(NoPageKey),
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<NoPageKey> {
                val factory = viewModelFactory {
                    initializer { PhotoImportViewModel(createSavedStateHandle(), imports).also { opened = it } }
                }
                PhotoButtons(room = 1, onAdded = { added += it }, imports = viewModel(factory = factory))
            }
        }
    )

    @Test
    fun `le choix en cours est encore là quand Android rouvre l'app`() {
        screen.show { PageWithButtons() }
        opened.import(listOf("a", "b"))
        screen.settle()

        screen.reopenAfterKill()
        assertTrue(screen.texts().toString(), screen.isShown("Il reste 1 place"))
        screen.tap("Ajouter 1 photo")

        assertEquals(listOf("a"), added)
    }

    @Test
    fun `trop de photos ne se perdent pas en silence`() {
        show()
        viewModel.import(listOf("a", "b"))
        screen.settle()
        assertTrue(added.isEmpty())
        assertTrue(screen.texts().toString(), screen.isShown("Il reste 1 place"))

        screen.tap("Ajouter 1 photo")

        assertEquals(listOf("a"), added)
    }

    @Test
    fun `seule la source photo touchee attend`() {
        imports.gate = CompletableDeferred()
        show()

        viewModel.import(listOf("choisie"))
        screen.settle()

        assertEquals(ImportSource.GALLERY, viewModel.uiState.value.importingSource)
        assertTrue(viewModel.uiState.value.isImporting)

        imports.gate.complete(Unit)
        screen.settle()
    }
}

package mg.beef.app.feature.meal

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.core.domain.GalleryCopies
import mg.beef.app.feature.meal.ui.ImportProblem
import mg.beef.app.feature.meal.ui.PhotoImportUiState
import mg.beef.app.feature.meal.ui.PhotoImportViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoImportViewModelTest {
    private val saved = SavedStateHandle()
    private val imports = FakePhotoImports()
    private val viewModel by lazy { PhotoImportViewModel(saved, imports) }
    private val state: PhotoImportUiState get() = viewModel.uiState.value

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `le choix en cours survit à l'arrêt de l'app`() {
        viewModel.aim("m1")
        viewModel.import(listOf("a", "b"))

        val reopened = PhotoImportViewModel(saved, imports).uiState.value
        assertEquals(PhotoImportUiState(picked = listOf("a", "b"), mealId = "m1"), reopened)
    }

    @Test
    fun `la préparation se voit, et une photo illisible se dit sans perdre les autres`() {
        imports.gate = CompletableDeferred()
        imports.unreadable = setOf("b")
        viewModel.import(listOf("a", "b", "c"))
        assertTrue(state.isImporting)

        imports.gate.complete(Unit)
        assertFalse(state.isImporting)
        assertEquals(listOf("a", "c") to ImportProblem.UNREADABLE, state.picked to state.problem)

        viewModel.import(listOf("d"))
        assertEquals("Le message part au choix suivant", null, state.problem)
    }

    @Test
    fun `une photo laissée de côté est effacée, une photo gardée ne l'est pas`() {
        viewModel.import(listOf("a", "b", "c"))
        viewModel.keepOnly(listOf("a", "c"))
        assertEquals(listOf("a", "c") to listOf("b"), state.picked to imports.deleted)

        viewModel.clear()
        assertEquals(emptyList<String>() to listOf("b"), state.picked to imports.deleted)
    }

    @Test
    fun `renoncer oublie tout`() {
        viewModel.aim("m1")
        viewModel.import(listOf("a"))
        viewModel.cancel()

        assertEquals(PhotoImportUiState(), state)
        assertEquals(listOf("a"), imports.deleted)
    }

    @Test
    fun `la galerie se propose une seule fois, et la photo n'attend pas la réponse`() {
        imports.galleryCopies = GalleryCopies.UNDECIDED
        viewModel.importCapture()
        assertEquals(listOf("prise") to true, state.picked to state.isAskingToKeep)
        assertTrue(
            "La question revient si l'app s'est arrêtée",
            PhotoImportViewModel(saved, imports).uiState.value.isAskingToKeep
        )

        viewModel.answerKeeping(isKept = true)
        assertEquals(1 to false, imports.copyCount to imports.hasCapture)

        viewModel.importCapture()
        assertFalse(state.isAskingToKeep)
        assertEquals(2, imports.copyCount)
    }

    @Test
    fun `un refus ne copie rien et ne se redemande pas`() {
        imports.galleryCopies = GalleryCopies.UNDECIDED
        viewModel.importCapture()
        viewModel.answerKeeping(isKept = false)
        viewModel.importCapture()

        assertFalse(state.isAskingToKeep)
        assertEquals(
            "L'original porte sa position : il ne reste pas",
            0 to false,
            imports.copyCount to imports.hasCapture
        )
    }

    @Test
    fun `une galerie pleine se dit, la photo reste dans Beef`() {
        imports.galleryCopies = GalleryCopies.KEPT
        imports.isGalleryFull = true
        viewModel.importCapture()

        assertEquals(listOf("prise") to ImportProblem.NOT_IN_GALLERY, state.picked to state.problem)
    }

    @Test
    fun `une photo choisie dans la galerie n'y est pas recopiée`() {
        imports.galleryCopies = GalleryCopies.KEPT
        viewModel.import(listOf("a"))

        assertEquals(0, imports.copyCount)
    }
}

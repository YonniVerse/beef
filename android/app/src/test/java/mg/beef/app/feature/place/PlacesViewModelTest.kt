package mg.beef.app.feature.place

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.domain.Refusal
import mg.beef.app.core.domain.RefusalReason
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.ui.PlacesViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlacesViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = MemoryPlaces()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `un lieu masqué quitte la carte et se retrouve depuis un ancien repas`() {
        val shown = Place("vu", "Vu", PlaceType.BAR, CityArea.center)
        repository.places.value = listOf(shown, shown.copy(id = "masque", isHidden = true))
        val viewModel = PlacesViewModel(repository)

        assertEquals(listOf("vu"), viewModel.uiState.value.places.map { it.id })
        assertEquals("masque", viewModel.uiState.value.find("masque")?.id)
    }

    @Test
    fun `un lieu ajouté apparaît et peut être montré sur le plan`() = runTest(dispatcher) {
        val added = Place("neuf", "Neuf", PlaceType.BAR, CityArea.center)
        val viewModel = PlacesViewModel(repository)

        repository.add(added)
        viewModel.focus(added.id)

        assertEquals(listOf(added), viewModel.uiState.value.places)
        assertEquals(added.id, viewModel.uiState.value.focusedId)
        viewModel.onFocused()
        assertNull(viewModel.uiState.value.focusedId)
    }

    @Test
    fun `un refus reste affiché jusqu'à ce qu'il soit lu`() {
        val refusal = Refusal(1, EntryKind.ADD_PLACE, "Coco Pizza", RefusalReason.DUPLICATE)
        val viewModel = PlacesViewModel(repository)

        repository.refusal.value = refusal
        assertEquals(refusal, viewModel.uiState.value.refusal)

        viewModel.dismissRefusal(refusal.id)
        assertNull(viewModel.uiState.value.refusal)
    }
}

package mg.beef.app.feature.place

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.place.data.EmbeddedPlaceRepository
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.ui.PlacesViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlacesViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val added = Place("neuf", "Neuf", PlaceType.BAR, CityArea.center)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun repositoryReading(readJson: () -> String) = EmbeddedPlaceRepository(readJson, { it }, dispatcher)

    @Test
    fun `un lieu ajouté apparaît et peut être montré sur le plan`() = runTest(dispatcher) {
        val repository = repositoryReading { "[]" }
        val viewModel = PlacesViewModel(repository)

        repository.add(added)
        viewModel.focus(added.id)

        assertEquals(listOf(added), viewModel.uiState.value.places)
        assertEquals(added.id, viewModel.uiState.value.focusedId)
        viewModel.onFocused()
        assertNull(viewModel.uiState.value.focusedId)
    }

    @Test
    fun `des lieux illisibles donnent une erreur`() {
        val viewModel = PlacesViewModel(repositoryReading { throw IOException() })

        assertTrue(viewModel.uiState.value.hasFailed)
    }
}

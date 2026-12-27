package mg.beef.app.feature.addplace

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.addplace.domain.Fix
import mg.beef.app.feature.addplace.ui.AddPlaceError
import mg.beef.app.feature.addplace.ui.AddPlaceViewModel
import mg.beef.app.feature.addplace.ui.LocationStatus
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceRepository
import mg.beef.app.feature.place.domain.PlaceType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddPlaceViewModelTest {
    private val spot = CityArea.center
    private val repository = MemoryPlaces()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun createViewModel(fix: Fix? = null) = AddPlaceViewModel(repository, locator = { fix })

    @Test
    fun `la position trouvée arrive avec sa précision`() {
        val fix = Fix(spot, accuracyMeters = 12)
        val viewModel = createViewModel(fix)

        viewModel.locate()

        assertEquals(LocationStatus.Found(fix), viewModel.uiState.value.location)
    }

    @Test
    fun `une position hors de la ville ou introuvable est dite`() {
        val farAway = createViewModel(Fix(GeoPoint(47.5, -18.9), accuracyMeters = 5))
        val lost = createViewModel(fix = null)

        farAway.locate()
        lost.locate()

        assertEquals(LocationStatus.OutOfCity, farAway.uiState.value.location)
        assertEquals(LocationStatus.NotFound, lost.uiState.value.location)
    }

    @Test
    fun `un lieu s'ajoute même si la position est refusée`() {
        val viewModel = createViewModel()

        viewModel.onLocationRefused()
        viewModel.submit("  Chez  Exemple ", PlaceType.STREET_FOOD, spot)

        val place = repository.places.value.single()
        assertEquals("Chez Exemple", place.name)
        assertEquals(PlaceType.STREET_FOOD, place.type)
        assertEquals(place.id, viewModel.uiState.value.addedId)
    }

    @Test
    fun `un nom vide est refusé`() {
        val viewModel = createViewModel()

        viewModel.submit("  ", PlaceType.BAR, spot)

        assertEquals(AddPlaceError.INVALID_NAME, viewModel.uiState.value.error)
        assertEquals(0, repository.places.value.size)
    }

    @Test
    fun `un lieu proche du même nom est signalé, puis ajouté si on confirme`() {
        repository.places.value = listOf(Place("1", "Coco Pizza", PlaceType.RESTAURANT, spot))
        val viewModel = createViewModel()

        viewModel.submit("coco pizza", PlaceType.RESTAURANT, spot)
        assertEquals(AddPlaceError.ALREADY_KNOWN, viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.addedId)

        viewModel.submit("coco pizza", PlaceType.RESTAURANT, spot)
        assertNotNull(viewModel.uiState.value.addedId)
    }

    @Test
    fun `le même nom à plus de 100 mètres est un autre lieu`() {
        val farther = GeoPoint(spot.longitude, spot.latitude + 0.002)
        repository.places.value = listOf(Place("1", "La Bouffe", PlaceType.RESTAURANT, farther))
        val viewModel = createViewModel()

        viewModel.submit("La Bouffe", PlaceType.RESTAURANT, spot)

        assertNotNull(viewModel.uiState.value.addedId)
    }
}

private class MemoryPlaces : PlaceRepository {
    override val places = MutableStateFlow(emptyList<Place>())

    override suspend fun add(place: Place) = places.update { it + place }
}

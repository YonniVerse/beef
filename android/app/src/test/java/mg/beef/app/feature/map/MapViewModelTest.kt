package mg.beef.app.feature.map

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.map.domain.District
import mg.beef.app.feature.map.domain.DistrictState
import mg.beef.app.feature.map.domain.GeoPoint
import mg.beef.app.feature.map.ui.MapViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {
    private val inside = GeoPoint(0.5, 0.5)
    private val outside = GeoPoint(5.0, 5.0)
    private val district = District(
        id = "1",
        name = "Triangle",
        label = inside,
        outlines = listOf(listOf(GeoPoint(0.0, 0.0), GeoPoint(2.0, 0.0), GeoPoint(0.0, 2.0), GeoPoint(0.0, 0.0)))
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `un appui dans un quartier le fait passer à l'état suivant`() {
        val viewModel = MapViewModel { listOf(district) }

        viewModel.onMapTouched(inside)

        assertEquals(DistrictState.DELIVERY, viewModel.uiState.value.stateOf(district))
        assertEquals(inside, viewModel.uiState.value.lastTouch?.point)
    }

    @Test
    fun `deux appuis au même point sont deux événements distincts`() {
        val viewModel = MapViewModel { listOf(district) }

        viewModel.onMapTouched(inside)
        val firstTouch = viewModel.uiState.value.lastTouch
        viewModel.onMapTouched(inside)

        assertNotEquals(firstTouch, viewModel.uiState.value.lastTouch)
    }

    @Test
    fun `un appui hors des quartiers ne change rien`() {
        val viewModel = MapViewModel { listOf(district) }
        val before = viewModel.uiState.value

        viewModel.onMapTouched(outside)

        assertEquals(before, viewModel.uiState.value)
    }
}

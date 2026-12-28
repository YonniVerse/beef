package mg.beef.app.feature.choose

import kotlin.random.Random
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.addplace.domain.Fix
import mg.beef.app.feature.choose.ui.ChooseUiState
import mg.beef.app.feature.choose.ui.ChooseViewModel
import mg.beef.app.feature.choose.ui.Here
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.GeoPoint
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChooseViewModelTest {
    private var fix = CompletableDeferred<Fix?>()
    private var searches = 0
    private val viewModel by lazy {
        ChooseViewModel({
            searches++
            fix.await()
        }, Random(0))
    }
    private val picked = GeoPoint(49.28, -12.29)
    private val here get() = viewModel.uiState.value.here

    @Before
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun `la position trouvée, absente ou hors de la ville se distingue`() {
        viewModel.locate()
        assertEquals(Here.Searching, here)
        fix.complete(Fix(CityArea.center, accuracyMeters = 12))
        assertEquals(Here.At(CityArea.center, isPicked = false), here)

        fix = CompletableDeferred<Fix?>(value = null)
        viewModel.locate()
        assertEquals(Here.NotFound, here)

        fix = CompletableDeferred(Fix(GeoPoint(2.35, 48.85), accuracyMeters = 12))
        viewModel.locate()
        assertEquals(Here.OutOfCity, here)
    }

    @Test
    fun `une position qui arrive tard ne remplace pas le point choisi`() {
        viewModel.locate()
        viewModel.pick(picked)
        fix.complete(Fix(CityArea.center, accuracyMeters = 12))
        assertEquals(Here.At(picked, isPicked = true), here)
        viewModel.locateIfUnknown()
        assertEquals(1, searches)
    }

    @Test
    fun `tout s'oublie en sortant, même une recherche en cours`() {
        viewModel.locate()
        viewModel.forget()
        fix.complete(Fix(CityArea.center, accuracyMeters = 12))
        assertEquals(ChooseUiState(), viewModel.uiState.value)
    }
}

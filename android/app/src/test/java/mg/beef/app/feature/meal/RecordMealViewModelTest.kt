package mg.beef.app.feature.meal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.addplace.domain.Fix
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealDraftRepository
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.domain.MealProblem
import mg.beef.app.feature.meal.ui.PositionStatus
import mg.beef.app.feature.meal.ui.RecordMealViewModel
import mg.beef.app.feature.meal.ui.RecordStart
import mg.beef.app.feature.meal.ui.RecordStep
import mg.beef.app.feature.place.MemoryPlaces
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val NOW = 5_000L

@OptIn(ExperimentalCoroutinesApi::class)
class RecordMealViewModelTest {
    private val places = MemoryPlaces()
    private val drafts = MemoryDrafts()
    private var fix: Fix? = Fix(GeoPoint(49.0, 0.0), accuracyMeters = 10)
    private var locateCount = 0
    private val members = setOf("ana", "ben")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        places.places.value = listOf(
            Place("ici", "Ici", PlaceType.BAR, GeoPoint(49.0, 0.0)),
            Place("loin", "Loin", PlaceType.BAR, GeoPoint(49.1, 0.0))
        )
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun open(placeId: String?, isChosen: Boolean, canLocate: Boolean = true): RecordMealViewModel {
        val locator = {
            locateCount++
            fix
        }
        return RecordMealViewModel(drafts, places, { locator() }) { NOW }
            .apply { start(RecordStart(placeId, isChosen, members), canLocate) }
    }

    private val RecordMealViewModel.draft get() = checkNotNull(uiState.value.draft)

    @Test
    fun `le lieu où l'on est et l'heure se proposent seuls`() {
        val draft = open("loin", isChosen = false).draft

        assertEquals("ici" to NOW, draft.placeId to draft.eatenAt)
        assertTrue(draft.isPositionProven)
        assertEquals(draft, drafts.kept)
    }

    @Test
    fun `un lieu choisi ne change pas, même si on est ailleurs`() {
        val viewModel = open("loin", isChosen = true)

        assertEquals("loin", viewModel.draft.placeId)
        assertFalse(viewModel.draft.isPositionProven)
        assertEquals(PositionStatus.FAR, viewModel.uiState.value.position)
    }

    @Test
    fun `sans permission, la position n'est pas demandée à l'ouverture`() {
        open("loin", isChosen = false, canLocate = false)
        assertEquals(0, locateCount)
    }

    @Test
    fun `le brouillon d'une livraison se reprend sans chercher la position`() {
        drafts.kept = MealDraft("m1", "ana", NOW, "ici", MealMode.DELIVERY).toggleDish("d1", "ana", null)

        val viewModel = open("loin", isChosen = true)

        assertEquals(drafts.kept, viewModel.draft)
        assertEquals(0, locateCount)
    }

    @Test
    fun `une étape incomplète retient, puis le repas s'enregistre une seule fois`() {
        val viewModel = open("ici", isChosen = true)
        viewModel.next()
        assertEquals(MealProblem.NOT_ENOUGH_PEOPLE, viewModel.uiState.value.problem)

        viewModel.change { it.togglePerson("ben") }
        viewModel.next()
        assertEquals(RecordStep.DISHES, viewModel.uiState.value.step)
        viewModel.change { it.toggleDish("d1", "ana", null).toggleDish("d1", "ben", null) }
        repeat(3) { viewModel.next() }

        assertEquals(1, drafts.recordCount)
        assertEquals(viewModel.draft.id, viewModel.uiState.value.recordedId)
    }
}

private class MemoryDrafts : MealDraftRepository {
    var kept: MealDraft? = null
    var recordCount = 0

    override suspend fun selfId() = "ana"

    override suspend fun load() = kept

    override suspend fun save(draft: MealDraft) {
        kept = draft
    }

    override suspend fun discard(draft: MealDraft) {
        kept = null
    }

    override suspend fun record(draft: MealDraft) {
        kept = null
        recordCount++
    }
}

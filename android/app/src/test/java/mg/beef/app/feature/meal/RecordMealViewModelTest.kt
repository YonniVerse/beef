package mg.beef.app.feature.meal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.addplace.domain.Fix
import mg.beef.app.feature.meal.domain.DishChoice
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealDraftRepository
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.domain.MealProblem
import mg.beef.app.feature.meal.ui.PlannedMeal
import mg.beef.app.feature.meal.ui.PositionStatus
import mg.beef.app.feature.meal.ui.RecordMealViewModel
import mg.beef.app.feature.meal.ui.RecordStart
import mg.beef.app.feature.meal.ui.RecordStep
import mg.beef.app.feature.order.MemoryOrders
import mg.beef.app.feature.place.MemoryPlaces
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val NOW = 5_000L

@OptIn(ExperimentalCoroutinesApi::class)
class RecordMealViewModelTest {
    private val places = MemoryPlaces()
    private val drafts = MemoryDrafts()
    private val orders = MemoryOrders()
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

    private fun open(
        placeId: String?,
        isChosen: Boolean,
        canLocate: Boolean = true,
        orderId: String? = null,
        planned: PlannedMeal? = null
    ): RecordMealViewModel {
        val locator = {
            locateCount++
            fix
        }
        return RecordMealViewModel(drafts, places, orders, { locator() }) { NOW }
            .apply { start(RecordStart(placeId, isChosen, members, orderId, planned), canLocate) }
    }

    private val RecordMealViewModel.draft get() = checkNotNull(uiState.value.draft)

    @Test
    fun `le lieu où l'on est et l'heure se proposent seuls`() {
        val draft = open("loin", isChosen = false).draft

        assertEquals("ici" to NOW, draft.placeId to draft.eatenAt)
        assertTrue(draft.isPositionProven)
        assertNull("Ouvrir la page ne commence pas un repas", drafts.kept)
    }

    @Test
    fun `la preuve trouvée seule se garde dès la première saisie`() {
        val viewModel = open("loin", isChosen = false)
        viewModel.change { it.togglePerson("ben") }

        assertEquals(viewModel.draft, drafts.kept)
        assertEquals("ici", drafts.kept?.provenPlaceId)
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
        drafts.kept = MealDraft("m1", "ana", NOW, "ici", MealMode.DELIVERY).withShare("ana", listOf(DishChoice("d1")))

        val viewModel = open("loin", isChosen = true)

        assertEquals(drafts.kept, viewModel.draft)
        assertEquals(0, locateCount)
    }

    @Test
    fun `une commande servie remplit le repas, et garde le lieu corrigé`() {
        runBlocking { orders.stop(orders.start("loin", MealMode.TAKEAWAY, startedAt = 0), stoppedAt = 1_200_000) }

        val first = open("loin", isChosen = true, orderId = "o1")

        assertEquals("loin" to MealMode.TAKEAWAY, first.draft.run { placeId to mode })
        assertEquals(20 to 1_200_000L, first.draft.run { extras.waitMinutes to eatenAt })
        first.change { it.at("ici") }
        assertEquals("ici", open("loin", isChosen = true, orderId = "o1").draft.placeId)
        first.restart()
        assertEquals("loin" to 20, first.draft.run { placeId to extras.waitMinutes })
    }

    @Test
    fun `une sortie donne son lieu et son heure au repas, même recommencé`() {
        val viewModel = open("loin", isChosen = true, planned = PlannedMeal("s1", plannedAt = 3_000))
        assertEquals(Triple("loin", 3_000L, "s1"), viewModel.draft.run { Triple(placeId, eatenAt, outingId) })

        viewModel.restart()
        assertEquals(Triple("loin", 3_000L, "s1"), viewModel.draft.run { Triple(placeId, eatenAt, outingId) })

        val early = open("loin", isChosen = true, planned = PlannedMeal("s1", plannedAt = NOW + 1))
        assertEquals("Un repas ne se note pas dans le futur", NOW, early.draft.eatenAt)
    }

    @Test
    fun `un repas déjà rempli dans un autre lieu ne clôt pas la sortie`() {
        drafts.kept = MealDraft("m1", "ana", NOW, "ici").withShare("ana", listOf(DishChoice("d1")))

        assertNull(open("loin", isChosen = true, planned = PlannedMeal("s1", 3_000)).draft.outingId)
        assertEquals("s1", open("ici", isChosen = true, planned = PlannedMeal("s1", 3_000)).draft.outingId)
    }

    @Test
    fun `un lieu fermé pour de bon ne se propose pas`() {
        places.places.value = places.places.value.map { if (it.id == "ici") it.copy(isClosed = true) else it }

        assertEquals("loin", open("loin", isChosen = false).draft.placeId)
    }

    @Test
    fun `une étape incomplète retient, puis le repas s'enregistre une seule fois`() {
        val viewModel = open("ici", isChosen = true)
        viewModel.next()
        assertEquals(MealProblem.NOT_ENOUGH_PEOPLE, viewModel.uiState.value.problem)

        viewModel.change { it.togglePerson("ben") }
        viewModel.next()
        assertEquals(RecordStep.DISHES, viewModel.uiState.value.step)
        repeat(3) { viewModel.next() }

        assertEquals(1, drafts.recordCount)
        assertEquals(viewModel.draft.id, viewModel.uiState.value.recordedId)
    }
}

private class MemoryDrafts : MealDraftRepository {
    var kept: MealDraft? = null
    var recordCount = 0

    override suspend fun selfId() = "ana"

    override suspend fun load(orderId: String?) = kept.takeIf { it?.orderId == orderId }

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

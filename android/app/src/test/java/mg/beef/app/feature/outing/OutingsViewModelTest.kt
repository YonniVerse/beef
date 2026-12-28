package mg.beef.app.feature.outing

import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.meal.ui.toMillis
import mg.beef.app.feature.outing.domain.CalendarMeal
import mg.beef.app.feature.outing.domain.OutingAnswer
import mg.beef.app.feature.outing.domain.OutingRepository
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.outing.ui.OutingsViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private val Evening = LocalDateTime.of(2026, 12, 30, 19, 30)

@OptIn(ExperimentalCoroutinesApi::class)
class OutingsViewModelTest {
    private val repository = MemoryOutings()
    private val outing = PlannedOuting("s1", "u1", Evening, "p1")

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `avant la première lecture, aucune sortie n'est dite absente`() {
        val viewModel = OutingsViewModel(repository)
        assertFalse(viewModel.uiState.value.isLoaded)

        repository.planned.tryEmit(listOf(outing))
        assertTrue(viewModel.uiState.value.isLoaded)
        assertEquals(listOf(outing), viewModel.uiState.value.outings)
    }

    @Test
    fun `chaque geste arrive au dépôt, sauf un changement qui n'en est pas un`() {
        val viewModel = OutingsViewModel(repository)
        viewModel.propose(Evening, null)
        viewModel.change(outing, Evening, "p1")
        viewModel.change(outing, Evening, null)
        viewModel.answer(outing, OutingAnswer.MAYBE)
        viewModel.cancel(outing)

        val at = Evening.toMillis()
        assertEquals(listOf("propose $at null", "change s1 $at null", "answer s1 MAYBE", "cancel s1"), repository.calls)
    }
}

private class MemoryOutings : OutingRepository {
    val planned = MutableSharedFlow<List<PlannedOuting>>(extraBufferCapacity = 1)
    val calls = mutableListOf<String>()

    override fun plannedOutings(): Flow<List<PlannedOuting>> = planned

    override fun calendarMeals(): Flow<List<CalendarMeal>> = flowOf(emptyList())

    override suspend fun propose(plannedAt: Long, placeId: String?): String {
        calls += "propose $plannedAt $placeId"
        return "s1"
    }

    override suspend fun change(id: String, plannedAt: Long, placeId: String?) {
        calls += "change $id $plannedAt $placeId"
    }

    override suspend fun answer(id: String, answer: OutingAnswer) {
        calls += "answer $id $answer"
    }

    override suspend fun cancel(id: String) {
        calls += "cancel $id"
    }
}

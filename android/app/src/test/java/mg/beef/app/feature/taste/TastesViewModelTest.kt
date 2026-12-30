package mg.beef.app.feature.taste

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mg.beef.app.feature.album.MemoryAlbum
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory
import mg.beef.app.feature.taste.domain.TasteRepository
import mg.beef.app.feature.taste.ui.TastesViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TastesViewModelTest {
    private val stored = answers(
        Triple(ANA, TasteFamily.PORK, TasteAnswer.NEVER),
        Triple(BEN, TasteFamily.CHEESE, TasteAnswer.MEH)
    )
    private val tastes = MemoryTastes(ANA, stored)

    private fun viewModelOf(repository: TasteRepository) =
        TastesViewModel(ANA, repository, MemoryAlbum(), Dispatchers.Unconfined)

    @Before
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMain() = Dispatchers.resetMain()

    private fun savedAnswers() = tastes.memory.value.answers[ANA]

    @Test
    fun `chaque réponse s'ajoute aux miennes, et retirer l'efface`() {
        val viewModel = viewModelOf(tastes)
        assertEquals(mapOf(TasteFamily.PORK to TasteAnswer.NEVER), viewModel.uiState.value?.answers)

        viewModel.answer(TasteFamily.CHEESE, TasteAnswer.LOVE)
        assertEquals(
            mapOf(TasteFamily.PORK to TasteAnswer.NEVER, TasteFamily.CHEESE to TasteAnswer.LOVE),
            savedAnswers()
        )
        viewModel.answer(TasteFamily.PORK, null)
        assertEquals(mapOf(TasteFamily.CHEESE to TasteAnswer.LOVE), savedAnswers())
        assertEquals(savedAnswers(), viewModel.uiState.value?.answers)
        assertEquals("Les goûts de Ben restent", stored.answers[BEN], tastes.memory.value.answers[BEN])
    }

    @Test
    fun `répondre avant la fin de la lecture n'efface pas les anciennes réponses`() {
        val isRead = CompletableDeferred<Unit>()
        val slow = object : TasteRepository by tastes {
            override val memory = flow {
                isRead.await()
                emit(tastes.memory.first())
            }
        }
        val viewModel = viewModelOf(slow)
        assertNull(viewModel.uiState.value)
        viewModel.answer(TasteFamily.CHEESE, TasteAnswer.LOVE)
        assertEquals(stored.answers[ANA], savedAnswers())

        isRead.complete(Unit)

        assertEquals(setOf(TasteFamily.PORK, TasteFamily.CHEESE), savedAnswers()?.keys)
    }

    @Test
    fun `deux réponses rapides arrivent toutes les deux, dans l'ordre`() {
        val gate = CompletableDeferred<Unit>()
        val sent = mutableListOf<Map<TasteFamily, TasteAnswer>>()
        val slow = object : TasteRepository by tastes {
            override suspend fun saveMyAnswers(answers: Map<TasteFamily, TasteAnswer>) {
                gate.await()
                sent += answers
            }
        }
        val viewModel = viewModelOf(slow)
        viewModel.answer(TasteFamily.RICE, TasteAnswer.LOVE)
        viewModel.answer(TasteFamily.RICE, TasteAnswer.MEH)
        gate.complete(Unit)

        assertEquals(TasteAnswer.MEH, sent.last()[TasteFamily.RICE])
        assertEquals(TasteAnswer.MEH, viewModel.uiState.value?.answers?.get(TasteFamily.RICE))
    }

    @Test
    fun `une personne sans réponse part de rien`() = runBlocking {
        val viewModel = viewModelOf(MemoryTastes(ANA, TasteMemory()))
        assertEquals(emptyMap<TasteFamily, TasteAnswer>(), viewModel.uiState.first { it != null }?.answers)
    }
}

package mg.beef.app.feature.meal

import android.app.Application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.mealJson
import mg.beef.app.feature.meal.domain.Criterion
import mg.beef.app.feature.meal.domain.RatingDraft
import mg.beef.app.feature.meal.ui.MealViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Une note commencée se retrouve en rouvrant le repas, sans qu'on demande rien. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class RatingDraftTest {
    @get:Rule
    val rule = ServerRule()
    private val phone by lazy { MealPhone(rule) }
    private val started = RatingDraft(mapOf("d1" to 4), mapOf(Criterion.PRICE to 2), "Très b")

    @Before
    fun receiveMeal() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        phone.start(mealJson("m1", isRated = false))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Un ViewModel neuf : la page a été fermée, ou l'app relancée. */
    private fun open(): MealViewModel {
        rule.answer(503)
        return MealViewModel("m1", phone.meals, phone.edits, flowOf(emptyList())).also { viewModel ->
            runBlocking { viewModel.uiState.first { it.isLoaded } }
        }
    }

    private fun kept() = runBlocking { phone.meals.ratingDraft("m1") }

    private fun waitFor(expected: RatingDraft?) = runBlocking {
        withTimeout(5_000) { while (kept() != expected) delay(10) }
    }

    @Test
    fun `une note commencée se retrouve en rouvrant le repas`() {
        open().keepRating(started)
        waitFor(started)

        assertEquals(started, open().ratingDraft)
    }

    @Test
    fun `revenir à la note de départ ne laisse pas de brouillon`() {
        val viewModel = open()
        viewModel.keepRating(started)
        viewModel.keepRating(RatingDraft())
        waitFor(null)

        assertNull(viewModel.ratingDraft)
    }

    @Test
    fun `une réception garde le brouillon, l'enregistrement l'efface`() {
        runBlocking { phone.meals.keepRatingDraft("m1", started) }
        phone.answerPage("meals" to listOf(mealJson("m1", isRated = false)))
        phone.sync()
        assertEquals(started, kept())

        phone.rate("d1" to 5)

        assertNull(kept())
    }

    @Test
    fun `le brouillon suit un repas réuni à un autre`() {
        runBlocking {
            phone.drafts.record(phone.draft.copy(id = "m5"))
            phone.meals.keepRatingDraft("m5", started)
        }
        phone.answerPage()
        phone.answerMeal(mealJson("m9", isRated = false))
        phone.sync()

        assertEquals(started, runBlocking { phone.meals.ratingDraft("m5") })
    }
}

package mg.beef.app.feature.meal

import android.app.Application
import java.lang.reflect.Proxy
import java.time.LocalDateTime
import kotlinx.coroutines.flow.flowOf
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.meal.domain.Criterion
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.domain.MealPerson
import mg.beef.app.feature.meal.domain.MealRating
import mg.beef.app.feature.meal.domain.MealRepository
import mg.beef.app.feature.meal.domain.RatingDraft
import mg.beef.app.feature.meal.ui.MealExits
import mg.beef.app.feature.meal.ui.MealScreen
import mg.beef.app.feature.meal.ui.MealViewModel
import mg.beef.app.feature.meal.ui.RatingEntry
import mg.beef.app.feature.meal.ui.RatingScreen
import mg.beef.app.feature.meal.ui.RecordMealExits
import mg.beef.app.feature.meal.ui.RecordMealScreen
import mg.beef.app.feature.meal.ui.RecordMealViewModel
import mg.beef.app.feature.meal.ui.RecordStart
import mg.beef.app.feature.meal.ui.RevealScreen
import mg.beef.app.feature.order.MemoryOrders
import mg.beef.app.feature.place.MemoryPlaces
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val MISSING = "Il manque une note. Remplis chaque ligne, puis enregistre."

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp")
class MealScreensTest {
    @get:Rule
    val screen = ScreenRule()
    private val reine = MealDish("reine", "Reine")
    private val meal = Meal(
        id = "m1",
        authorId = "ana",
        placeId = "p1",
        placeName = "Su e Giù",
        eatenAt = LocalDateTime.of(2026, 12, 12, 19, 30),
        mode = MealMode.TAKEAWAY,
        selfId = "ana",
        people = listOf(MealPerson("ana", "Ana", true, "ana", listOf(reine)), MealPerson("ben", "Ben", true))
    )

    @Test
    fun `après la révélation, un appui ramène au repas`() {
        var closeCount = 0
        val rating = MealRating("ana", mapOf("reine" to 4), emptyMap())
        screen.show { RevealScreen(meal.copy(ratings = listOf(rating), isRevealed = true), { }) { closeCount++ } }

        screen.tap("Voir les notes")
        screen.settle()
        screen.tap("Revenir au repas")

        assertEquals(1, closeCount)
    }

    @Test
    fun `une note incomplète désigne ses lignes, et le message part dès qu'on corrige`() {
        val started = RatingDraft(scores = mapOf(Criterion.QUANTITY to 3))
        screen.show { RatingScreen(meal, RatingEntry(started, { }, { }), onClose = { }) }
        assertFalse(screen.texts().toString(), screen.texts().any { "à noter" in it })

        screen.tap("Enregistrer ma note")
        assertTrue(MISSING in screen.texts())
        assertEquals(listOf("Reine : à noter", "Prix : à noter", "Service : à noter"), missingLines())

        screen.tap("5")
        assertFalse("Le message reste pendant qu'on corrige", MISSING in screen.texts())
        assertEquals(listOf("Prix : à noter", "Service : à noter"), missingLines())
    }

    private fun missingLines() = screen.texts().filter { "à noter" in it }

    @Test
    fun `« Continuer » garde sa place d'une étape à l'autre`() {
        val places = MemoryPlaces()
        val place = Place("p1", "Su e Giù", PlaceType.RESTAURANT, CityArea.center)
        val viewModel = RecordMealViewModel(MemoryDrafts(), places, MemoryOrders(), { null }) { 5_000 }
        val members = listOf(CrewMember("ana", "Ana"), CrewMember("ben", "Ben"))
        val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, "ana")
        val start = RecordStart("p1", isChosen = true, memberIds = setOf("ana", "ben"))
        val exits = RecordMealExits(onClose = { }, onRecorded = { }, onAddDish = { })
        screen.show { RecordMealScreen(start, listOf(place), crew, exits, viewModel) }
        viewModel.change { it.togglePerson("ben") }
        screen.settle()
        val first = screen.boundsOf("Continuer")

        screen.tap("Continuer")

        assertTrue(screen.texts().toString(), "Tes plats" in screen.texts())
        assertEquals(first, screen.boundsOf("Continuer"))
    }

    @Test
    fun `la page du repas ouvre la révélation sans promettre déjà les notes`() {
        val rating = MealRating("ana", mapOf("reine" to 4), emptyMap())
        val revealed = meal.copy(ratings = listOf(rating), isRevealed = true)
        val viewModel = MealViewModel("m1", OneMeal(revealed), unused(), flowOf(emptyList()))
        screen.show { MealScreen("m1", false, emptyList(), MealExits({ }, { }, { }), viewModel) }
        screen.settle()

        screen.tap("Ouvrir la révélation")
        screen.settle()

        assertTrue(screen.texts().toString(), "Voir les notes" in screen.texts())
    }
}

private class OneMeal(private val meal: Meal) : MealRepository by unused() {
    override fun observe(mealId: String) = flowOf(meal)

    override suspend fun ratingDraft(mealId: String): RatingDraft? = null

    override suspend fun refresh(mealId: String) = Unit
}

/** Rien de ce contrat ne sert au test : l'appeler le fait échouer. */
private inline fun <reified T> unused(): T =
    Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
        error("Appel inattendu : ${method.name}")
    } as T

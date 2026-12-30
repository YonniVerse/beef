package mg.beef.app.feature.meal

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import java.lang.reflect.Proxy
import java.time.LocalDateTime
import kotlinx.coroutines.flow.flowOf
import mg.beef.app.BeefApplication
import mg.beef.app.R
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.meal.domain.Criterion
import mg.beef.app.feature.meal.domain.DishChoice
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealGain
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.domain.MealPerson
import mg.beef.app.feature.meal.domain.MealPhoto
import mg.beef.app.feature.meal.domain.MealProblem
import mg.beef.app.feature.meal.domain.MealRating
import mg.beef.app.feature.meal.domain.MealRepository
import mg.beef.app.feature.meal.domain.RatingDraft
import mg.beef.app.feature.meal.ui.MealExits
import mg.beef.app.feature.meal.ui.MealScreen
import mg.beef.app.feature.meal.ui.MealViewModel
import mg.beef.app.feature.meal.ui.PickedValue
import mg.beef.app.feature.meal.ui.RatingEntry
import mg.beef.app.feature.meal.ui.RatingScreen
import mg.beef.app.feature.meal.ui.RecordMealExits
import mg.beef.app.feature.meal.ui.RecordMealScreen
import mg.beef.app.feature.meal.ui.RecordMealViewModel
import mg.beef.app.feature.meal.ui.RecordStart
import mg.beef.app.feature.meal.ui.RevealScreen
import mg.beef.app.feature.meal.ui.RevealedRatings
import mg.beef.app.feature.meal.ui.messageFor
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishSize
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
    private val members = listOf(CrewMember("ana", "Ana"), CrewMember("ben", "Ben"))
    private val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, "ana")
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
        screen.show { RevealScreen(meal.copy(ratings = listOf(rating), isRevealed = true), crew, { }) { closeCount++ } }

        screen.tap("Voir les notes")
        screen.settle()
        screen.tap("Revenir au repas")

        assertEquals(1, closeCount)
    }

    @Test
    fun `chacun rejoint sa note, et le verdict remplace la question`() {
        val people = listOf(meal.people[0], MealPerson("ben", "Ben", true, "ana", listOf(reine)))
        val ratings = listOf("ana" to 5, "ben" to 2).map { (id, score) ->
            MealRating(id, mapOf("reine" to score), emptyMap())
        }
        screen.show { RevealScreen(meal.copy(people = people, ratings = ratings, isRevealed = true), crew, { }) { } }
        assertTrue("Reine, c'était comment ?" in screen.spokenTexts())
        assertTrue("Personne n'a de note avant l'appui", screen.isDescribed("Ana") && screen.isDescribed("Ben"))

        screen.tap("Voir les notes")
        screen.settle()

        assertTrue("Reine : pas d'accord !" in screen.spokenTexts())
        assertTrue(screen.boundsOf("Ben : 2 sur 5").right < screen.boundsOf("Ana : 5 sur 5").left)
    }

    private fun rate(meal: Meal, start: RatingDraft = RatingDraft(), onSave: (RatingDraft) -> Unit = { }) =
        screen.show { RatingScreen(meal, RatingEntry(start, { }, onSave), onClose = { }) }

    @Test
    fun `on note un plat à la fois, puis le reste du repas`() {
        val royale = MealDish("royale", "Royale")
        val people = listOf(MealPerson("ana", "Ana", false, "ana", listOf(reine, royale)), MealPerson("ben", "Ben"))
        var saved: RatingDraft? = null
        rate(meal.copy(people = people)) { saved = it }
        assertTrue(screen.texts().toString(), "Reine, c'était comment ?" in screen.texts())
        assertTrue("Ben verra ta note après avoir donné la sienne." in screen.texts())

        screen.tap("Et Royale ?")
        assertTrue("Rien ne passe sans note", "Donne d'abord une note à ce plat." in screen.texts())
        screen.tap("Reine : 4, Bon")
        assertEquals(true, screen.semanticsOf("Reine : 4, Bon")[SemanticsProperties.Selected])
        screen.tap("Et Royale ?")
        screen.tap("Royale : 2, Bof")
        screen.tap("Et le reste du repas")
        listOf("Quantité : 3, Correcte", "Rapport qualité-prix : 5, Très bon prix", "Service : 1, Mauvais")
            .forEach(screen::tap)
        screen.tap("Enregistrer ma note")

        assertEquals(mapOf("reine" to 4, "royale" to 2), saved?.tastes)
        assertEquals(listOf(3, 5, 1), saved?.scores?.values?.toList())
    }

    @Test
    fun `le retour ramène au plat d'avant sans perdre sa note`() {
        rate(meal, RatingDraft(tastes = mapOf("reine" to 4)))
        screen.tap("Et le reste du repas")
        assertTrue("Le reste du repas" in screen.texts())

        screen.pressBack()

        assertEquals(true, screen.semanticsOf("Reine : 4, Bon")[SemanticsProperties.Selected])
    }

    @Test
    fun `une note incomplète désigne ses lignes, et le message part dès qu'on corrige`() {
        rate(meal, RatingDraft(mapOf("reine" to 5), mapOf(Criterion.QUANTITY to 3)))
        screen.tap("Et le reste du repas")
        assertFalse(screen.texts().toString(), screen.texts().any { "à noter" in it })

        screen.tap("Enregistrer ma note")
        assertTrue(MISSING in screen.texts())
        assertEquals(listOf("Rapport qualité-prix : à noter", "Service : à noter"), missingLines())

        screen.tap("Rapport qualité-prix : 4, Bon prix")
        assertFalse("Le message reste pendant qu'on corrige", MISSING in screen.texts())
        assertEquals(listOf("Service : à noter"), missingLines())
    }

    private fun revealed(gain: MealGain?): List<String> {
        val rating = MealRating("ana", mapOf("reine" to 4), emptyMap())
        screen.show { RevealScreen(meal.copy(ratings = listOf(rating), isRevealed = true, gain = gain), crew, { }) { } }
        assertFalse("Rien ne se lit avant l'appui", screen.spokenTexts().any { "sur 112" in it })
        screen.tap("Voir les notes")
        screen.settle()
        return screen.spokenTexts()
    }

    @Test
    fun `la révélation dit ce que le repas a ajouté`() {
        val sentences = mapOf(
            MealGain(3, 43, 112) to "3 nouveaux plats, 43 sur 112",
            MealGain(1, 41, 112) to "1 nouveau plat, 41 sur 112",
            MealGain(0, 40, 112) to "Aucun nouveau plat, 40 sur 112"
        )

        sentences.forEach { (gain, sentence) -> assertTrue(sentence, sentence in revealed(gain)) }
        assertTrue("Rien sans carte", revealed(null).none { "nouveau" in it })
    }

    @Test
    fun `la preuve d'une livraison se demande comme une photo`() {
        assertEquals(R.string.error_meal_photo, MealProblem.NO_PROOF.messageFor(MealMode.DELIVERY))
        assertEquals(R.string.error_meal_proof, MealProblem.NO_PROOF.messageFor(MealMode.TAKEAWAY))
    }

    @Test
    @Config(application = BeefApplication::class)
    fun `une livraison sans photo dit quoi ajouter`() {
        val drafts = MemoryDrafts()
        drafts.kept = MealDraft("m1", "ana", 1_000, "p1", MealMode.DELIVERY, setOf("ana", "ben"))
        val viewModel = RecordMealViewModel(drafts, MemoryPlaces(), MemoryOrders(), { null }) { 5_000 }
        val start = RecordStart("p1", isChosen = true, memberIds = setOf("ana", "ben"))
        val exits = RecordMealExits(onClose = { }, onRecorded = { }, onAddDish = { })
        screen.show { RecordMealScreen(start, emptyList(), crew, exits, viewModel) }
        screen.tap("Choisir les plats")
        screen.tap("Continuer sans plat")
        assertFalse("La position ne prouve pas une livraison", "Utiliser ma position" in screen.texts())

        screen.tap("Enregistrer le repas")

        assertTrue(screen.texts().toString(), "Ajoute une photo du repas." in screen.texts())
    }

    @Test
    fun `le détail des notes se range par plat, avec les commentaires et les anciens membres`() {
        val people = listOf(
            MealPerson("ana", "Ana", true, "ana", listOf(reine)),
            MealPerson("x", "Ancien membre", true, "x", listOf(reine, MealDish("coco", "Poulet coco")))
        )
        val ratings = listOf(
            MealRating("ana", mapOf("reine" to 4), mapOf(Criterion.QUANTITY to 3)),
            MealRating("x", mapOf("reine" to 2, "coco" to 5), mapOf(Criterion.QUANTITY to 1), "On y retourne")
        )
        screen.show { RevealedRatings(meal.copy(people = people, ratings = ratings), crew) }

        val texts = screen.texts()
        val lines = listOf(
            "Reine : pas d'accord !", "Reine", "À deux", "Ana 4, Ancien membre 2", "Poulet coco", "Ancien membre 5",
            "Le reste du repas", "Quantité", "Ana 3, Ancien membre 1", "« On y retourne »"
        )
        assertEquals(lines, texts.filter { it in lines })
    }

    private fun missingLines() = screen.texts().filter { "à noter" in it }

    @Test
    fun `le bouton du bas garde sa place d'une étape à l'autre`() {
        val places = MemoryPlaces()
        val place = Place("p1", "Su e Giù", PlaceType.RESTAURANT, CityArea.center)
        val viewModel = RecordMealViewModel(MemoryDrafts(), places, MemoryOrders(), { null }) { 5_000 }
        val start = RecordStart("p1", isChosen = true, memberIds = setOf("ana", "ben"))
        val exits = RecordMealExits(onClose = { }, onRecorded = { }, onAddDish = { })
        screen.show { RecordMealScreen(start, listOf(place), crew, exits, viewModel) }
        viewModel.change { it.togglePerson("ben") }
        screen.settle()
        val first = screen.boundsOf("Choisir les plats")

        screen.tap("Choisir les plats")

        assertEquals(first.center.y, screen.boundsOf("Continuer sans plat").center.y)
    }

    @Test
    @Config(application = BeefApplication::class)
    fun `la page du repas ouvre la révélation sans promettre déjà les notes`() {
        val rating = MealRating("ana", mapOf("reine" to 4), emptyMap())
        val revealed = meal.copy(ratings = listOf(rating), isRevealed = true)
        val viewModel = MealViewModel("m1", OneMeal(revealed), unused(), flowOf(emptyList()))
        screen.show { MealScreen("m1", false, emptyList(), crew, MealExits({ }, { }, { }), viewModel) }
        screen.settle()

        screen.tap("Ouvrir la révélation")
        screen.settle()

        assertTrue(screen.texts().toString(), "Voir les notes" in screen.texts())
    }

    @Test
    @Config(application = BeefApplication::class)
    fun `une photo ajoutée se retire avant d'enregistrer le repas`() {
        val drafts = MemoryDrafts()
        val draft = MealDraft("m1", "ana", 1_000, "p1", MealMode.TAKEAWAY, setOf("ana", "ben"))
        drafts.kept = draft.copy(photoIds = listOf("f1", "f2"))
        val viewModel = RecordMealViewModel(drafts, MemoryPlaces(), MemoryOrders(), { null }) { 5_000 }
        val start = RecordStart("p1", isChosen = true, memberIds = setOf("ana", "ben"))
        val exits = RecordMealExits(onClose = { }, onRecorded = { }, onAddDish = { })
        screen.show { RecordMealScreen(start, emptyList(), crew, exits, viewModel) }
        screen.tap("Choisir les plats")
        screen.tap("Continuer sans plat")

        screen.tap("Retirer la photo")

        assertEquals(listOf("f2"), viewModel.uiState.value.draft?.photoIds)
    }

    @Test
    @Config(application = BeefApplication::class)
    fun `ma photo se supprime depuis le repas avant la note, pas celle d'un ami`() {
        val photos = listOf("f1" to "ana", "f2" to "ben").map { (id, author) ->
            MealPhoto(id, "file:/$id", "file:/$id", author)
        }
        val meals = OneMeal(meal.copy(photos = photos))
        val viewModel = MealViewModel("m1", meals, unused(), flowOf(emptyList()))
        screen.show { MealScreen("m1", false, emptyList(), crew, MealExits({ }, { }, { }), viewModel) }
        screen.settle()

        screen.scrollToEnd()
        screen.tap("Photo 2")
        assertFalse("La photo est ouverte", "Sur la table" in screen.texts())
        assertFalse("Supprimer" in screen.texts())
        screen.tap("Fermer")
        screen.tap("Photo 1")
        screen.tap("Supprimer")
        assertEquals("Rien ne part sans confirmation", emptyList<String>(), meals.deletedIds)
        screen.tap("Supprimer la photo")

        assertEquals(listOf("f1"), meals.deletedIds)
        assertTrue(screen.texts().toString(), "Photos" in screen.texts())
    }

    @Test
    @Config(application = BeefApplication::class)
    fun `un plat touché se partage d'un appui sur un visage`() {
        val dish = Dish("reine", "Reine", sizes = listOf(DishSize(price = 30_000)))
        val place = Place("p1", "Su e Giù", PlaceType.RESTAURANT, CityArea.center, dishes = listOf(dish))
        val drafts = MemoryDrafts()
        drafts.kept = MealDraft("m1", "ana", 1_000, "p1", MealMode.ON_SITE, setOf("ana", "ben"))
        val viewModel = RecordMealViewModel(drafts, MemoryPlaces(), MemoryOrders(), { null }) { 5_000 }
        val start = RecordStart("p1", isChosen = true, memberIds = setOf("ana", "ben"))
        val exits = RecordMealExits(onClose = { }, onRecorded = { }, onAddDish = { })
        screen.show { RecordMealScreen(start, listOf(place), crew, exits, viewModel) }
        screen.tap("Choisir les plats")

        screen.tap("Reine")
        assertTrue(screen.texts().toString(), "À partager ?" in screen.texts())
        screen.tap("Ben")

        assertTrue("Partagé avec Ben" in screen.texts())
        assertEquals(ToggleableState.On, screen.semanticsOf("Ben")[SemanticsProperties.ToggleableState])
        assertEquals(listOf(DishChoice("reine", null, listOf("ben"))), viewModel.uiState.value.draft?.shareOf("ana"))
        assertTrue("Continuer avec 1 plat" in screen.texts())
    }

    @Test
    @Config(application = BeefApplication::class)
    fun `sur la table, un plat partagé n'est écrit qu'une fois`() {
        val shared = reine.copy(price = 30_000)
        val people = listOf(
            MealPerson("ana", "Ana", false, "ana", listOf(shared.copy(sharedWith = listOf("ben")))),
            MealPerson("ben", "Ben", false, "ana", listOf(shared.copy(sharedWith = listOf("ana"))))
        )
        val viewModel = MealViewModel("m1", OneMeal(meal.copy(people = people)), unused(), flowOf(emptyList()))
        screen.show { MealScreen("m1", false, emptyList(), crew, MealExits({ }, { }, { }), viewModel) }
        screen.settle()

        assertEquals(1, screen.texts().count { it == "Reine" })
        assertTrue(screen.texts().toString(), screen.texts().any { it.startsWith("À deux, 30") })
    }

    @Test
    fun `le lieu absent reste pressable par TalkBack`() {
        var picked = false
        screen.show {
            PickedValue("Lieu", null, "À choisir") { picked = true }
        }

        val semantics = screen.semanticsOf("Lieu, choisir le lieu")
        assertTrue(SemanticsActions.OnClick in semantics)
        screen.tap("Lieu, choisir le lieu")
        assertTrue(picked)
    }
}

private class OneMeal(private val meal: Meal) : MealRepository by unused() {
    override fun observe(mealId: String) = flowOf(meal)

    val deletedIds = mutableListOf<String>()

    override suspend fun deletePhoto(mealId: String, photoId: String, isSent: Boolean) {
        deletedIds += photoId
    }

    override suspend fun ratingDraft(mealId: String): RatingDraft? = null

    override suspend fun refresh(mealId: String) = Unit
}

/** Rien de ce contrat ne sert au test : l'appeler le fait échouer. */
private inline fun <reified T> unused(): T =
    Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
        error("Appel inattendu : ${method.name}")
    } as T

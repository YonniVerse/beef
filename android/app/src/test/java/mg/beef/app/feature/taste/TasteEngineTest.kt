package mg.beef.app.feature.taste

import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.taste.domain.Budget
import mg.beef.app.feature.taste.domain.PlaceRequest
import mg.beef.app.feature.taste.domain.SuggestionReason
import mg.beef.app.feature.taste.domain.TasteAnswer.LOVE
import mg.beef.app.feature.taste.domain.TasteAnswer.MEH
import mg.beef.app.feature.taste.domain.TasteAnswer.NEVER
import mg.beef.app.feature.taste.domain.TasteEngine
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TasteEngineTest {
    private val cheese = pizza("3 Formaggi", ingredients = "Mozzarella, brie")
    private val ham = pizza("Prosciutto", ingredients = "Jambon")
    private val fish = pizza("Diego", ingredients = "Poisson fumé")

    private fun rank(memory: TasteMemory, vararg people: String) =
        TasteEngine(memory, NOW).rankDishes(listOf(cheese, ham, fish), people.toList())

    private fun namesFor(memory: TasteMemory, vararg people: String) = rank(memory, *people).map { it.dish.name }

    private fun placesFor(memory: TasteMemory, request: PlaceRequest, vararg places: Place) =
        TasteEngine(memory, NOW).suggestPlaces(places.toList(), request)

    @Test
    fun `une personne nouvelle garde l'ordre de la carte et se sait peu connue`() {
        assertEquals(listOf("3 Formaggi", "Prosciutto", "Diego"), namesFor(TasteMemory(), ANA))
        val found = placesFor(TasteMemory(), PlaceRequest(listOf(ANA, BEN)), place("p", cheese))
        assertEquals(listOf(ANA, BEN), found.littleKnownIds)
    }

    @Test
    fun `une seule note ne change que le plat noté`() {
        val liked = rank(TasteMemory(eaten = listOf(ham.eatenBy(ANA, 5))), ANA)
        assertEquals("Prosciutto", liked.first().dish.name)
        assertTrue("trop tôt pour dire qu'elle aime le porc", liked.all { it.reason == null })
        val disliked = TasteMemory(eaten = listOf(cheese.eatenBy(ANA, 1)))
        assertEquals(listOf("Prosciutto", "Diego", "3 Formaggi"), namesFor(disliked, ANA))
    }

    @Test
    fun `des notes répétées deviennent une habitude, mais un goût déclaré l'emporte`() {
        val seaDishes = (1..4).map { dish("Poisson $it").eatenBy(ANA, 5) }
        val others = (1..4).map { dish("Riz $it").eatenBy(ANA, 2) }
        val memory = TasteMemory(eaten = seaDishes + others)

        val first = rank(memory, ANA).first()
        assertEquals("Diego", first.dish.name)
        assertEquals(SuggestionReason.LovedFamily(TasteFamily.FISH, listOf(ANA)), first.reason)

        val declared = memory.copy(answers = mapOf(ANA to mapOf(TasteFamily.FISH to MEH, TasteFamily.CHEESE to LOVE)))
        assertEquals(listOf("3 Formaggi", "Prosciutto", "Diego"), namesFor(declared, ANA))
        assertEquals(TasteFamily.CHEESE, rank(declared, ANA).firstNotNullOf { it.reason }.family)
    }

    @Test
    fun `les notes récentes comptent plus que les anciennes`() {
        val old = (1..3).map { dish("Poisson $it").eatenBy(ANA, 1, daysAgo = 900) }
        val recent = (4..6).map { dish("Poisson $it").eatenBy(ANA, 5, daysAgo = 5) }
        val others = (1..6).map { dish("Riz $it").eatenBy(ANA, 3, daysAgo = 5) }
        assertEquals("Diego", namesFor(TasteMemory(eaten = old + recent + others), ANA).first())
    }

    @Test
    fun `jamais exclut le plat, et un plat mal décrit porte un doute`() {
        val never = answers(Triple(ANA, TasteFamily.PORK, NEVER))
        assertEquals(listOf("3 Formaggi", "Diego"), namesFor(never, ANA))
        assertEquals("un ami présent compte aussi", listOf("3 Formaggi", "Diego"), namesFor(never, BEN, ANA))

        val special = pizza("Spéciale", ingredients = "")
        val ranked = TasteEngine(never, NOW).rankDishes(listOf(special, fish), listOf(BEN, ANA))
        assertEquals(listOf("Diego", "Spéciale"), ranked.map { it.dish.name })
        assertEquals(listOf(emptyList(), listOf(ANA)), ranked.map { it.doubtIds })
    }

    @Test
    fun `un lieu sans plat possible pour quelqu'un est écarté`() {
        val never = answers(Triple(ANA, TasteFamily.PORK, NEVER))
        val request = PlaceRequest(listOf(ANA, BEN), Budget(60_000))
        val found = placesFor(never, request, place("porc", ham), place("mixte", ham, fish))

        assertEquals(listOf("mixte"), found.fitting.map { it.place.id })
        assertEquals("Diego", found.fitting.single().plates.first { it.personIds == listOf(ANA) }.dish.name)
    }

    @Test
    fun `des goûts opposés mènent au lieu qui contente tout le monde`() {
        val opposed = answers(
            Triple(ANA, TasteFamily.CHEESE, LOVE),
            Triple(ANA, TasteFamily.FISH, MEH),
            Triple(BEN, TasteFamily.FISH, LOVE),
            Triple(BEN, TasteFamily.CHEESE, MEH)
        )
        val request = PlaceRequest(listOf(ANA, BEN))
        val places = arrayOf(place("fromage", cheese), place("mer", fish), place("deux", cheese, fish))
        val found = placesFor(opposed, request, *places)
        assertEquals("deux", found.fitting.first().place.id)
        assertEquals(listOf("3 Formaggi", "Diego"), found.fitting.first().plates.map { it.dish.name })
    }

    @Test
    fun `une note encore secrète ne sert qu'à son auteur et ne se raconte pas`() {
        val secret = (1..4).map { fish.copy(id = "f$it").eatenBy(ANA, 5).copy(isRevealed = false) } +
            fish.eatenBy(ANA, 5).copy(isRevealed = false) + (1..4).map { dish("Riz $it").eatenBy(ANA, 1) }
        val memory = TasteMemory(eaten = secret)

        assertEquals("Diego", namesFor(memory, ANA).first())
        assertTrue(rank(memory, ANA).all { it.reason == null })
        assertEquals(rank(TasteMemory(), BEN).map { it.score }, rank(memory, BEN).map { it.score })
    }

    @Test
    fun `la moyenne révélée du groupe guide qui n'a pas goûté`() {
        val memory = TasteMemory(eaten = listOf(fish.eatenBy(ANA, 5), fish.eatenBy(BEN, 5), cheese.eatenBy(BEN, 1)))
        assertEquals(listOf("Diego", "Prosciutto", "3 Formaggi"), namesFor(memory, CLEO))
    }

    @Test
    fun `fermé, masqué et bar ne sont pas proposés, sauf bar demandé`() {
        val places = arrayOf(
            place("fermé", cheese).copy(isClosed = true),
            place("masqué", cheese).copy(isHidden = true),
            place("bar", cheese).copy(type = PlaceType.BAR),
            place("ouvert", cheese)
        )
        fun ids(request: PlaceRequest) = placesFor(TasteMemory(), request, *places).fitting.map { it.place.id }
        assertEquals(listOf("ouvert"), ids(PlaceRequest(Friends)))
        assertEquals(listOf("bar", "ouvert"), ids(PlaceRequest(Friends, hasBars = true)))
    }

    @Test
    fun `favori, distance et visite récente départagent, sinon l'ordre reçu reste`() {
        val base = listOf("a", "b", "c").map { place(it, cheese) }
        val request = PlaceRequest(Friends)
        fun order(places: List<Place>, memory: TasteMemory = TasteMemory()) =
            placesFor(memory, request.copy(here = Center), *places.toTypedArray()).fitting.map { it.place.id }

        assertEquals(listOf("a", "b", "c"), order(base))
        assertEquals(listOf("c", "a", "b"), order(base.map { if (it.id == "c") it.copy(fanIds = listOf(BEN)) else it }))
        val far = GeoPoint(Center.longitude, Center.latitude + 0.01)
        assertEquals(listOf("b", "c", "a"), order(base.map { if (it.id == "a") it.copy(position = far) else it }))
        val yesterday = TasteMemory(eaten = listOf(fish.eatenBy(ANA, null, daysAgo = 1).copy(placeId = "b")))
        assertEquals(listOf("a", "c", "b"), order(base, yesterday))
    }

    @Test
    fun `les raisons sont vraies et au plus deux`() {
        val love = answers(Triple(ANA, TasteFamily.CHEESE, LOVE), Triple(BEN, TasteFamily.CHEESE, LOVE))
        val request = PlaceRequest(listOf(ANA, BEN), Budget(50_000))
        val known = place("p", cheese, ham).copy(fanIds = listOf(BEN, "absent"))
        val loved = SuggestionReason.LovedFamily(TasteFamily.CHEESE, listOf(ANA, BEN))

        val reasons = placesFor(love, request, known).fitting.single().reasons
        assertEquals(listOf(loved, SuggestionReason.Favorite(listOf(BEN))), reasons)
        assertEquals(
            listOf(SuggestionReason.NewDishes(1), SuggestionReason.UnderBudget(10_000)),
            placesFor(TasteMemory(), request, place("p", ham)).fitting.single().reasons
        )
    }

    @Test
    fun `un dessert ne sert de repas que s'il n'y a rien d'autre`() {
        val love = answers(Triple(ANA, TasteFamily.SWEET, LOVE), Triple(BEN, TasteFamily.FISH, NEVER))
        val flan = dish("Flan", category = DishCategory.DESSERT)
        val found = placesFor(love, PlaceRequest(listOf(ANA, BEN)), place("p", flan, fish)).fitting.single()
        assertEquals(listOf("Diego", "Flan"), found.plates.map { it.dish.name })
    }

    @Test
    fun `sans personne ou sans plat, rien n'est proposé`() {
        assertTrue(placesFor(TasteMemory(), PlaceRequest(emptyList()), place("p", cheese)).fitting.isEmpty())
        assertTrue(namesFor(TasteMemory()).isEmpty())
        val unknown = placesFor(TasteMemory(), PlaceRequest(Friends), place("sans carte")).fitting.single()
        assertTrue(unknown.plates.isEmpty())
        assertFalse(unknown.total.isExact)
    }

    @Test
    fun `un plat retiré de la carte compte dans les goûts, mais ne se propose plus`() {
        val gone = cheese.copy(id = "ancien", isRetired = true)
        val memory = TasteMemory(eaten = listOf(gone.eatenBy(ANA, 5)))
        val dishes = TasteEngine(memory, NOW).rankDishes(listOf(gone, ham), listOf(ANA))
        val found = placesFor(memory, PlaceRequest(listOf(ANA)), place("p", gone, ham))

        assertEquals(listOf(ham), dishes.map { it.dish })
        assertEquals(listOf(ham), found.fitting.single().plates.map { it.dish })
    }
}

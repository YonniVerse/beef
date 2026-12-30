package mg.beef.app.feature.taste

import kotlin.random.Random
import kotlin.time.measureTime
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishSize
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.taste.domain.Budget
import mg.beef.app.feature.taste.domain.DishAppeal
import mg.beef.app.feature.taste.domain.GroupPlanner
import mg.beef.app.feature.taste.domain.PizzaOption
import mg.beef.app.feature.taste.domain.PlaceRequest
import mg.beef.app.feature.taste.domain.PlaceSuggestion
import mg.beef.app.feature.taste.domain.PlanTotal
import mg.beef.app.feature.taste.domain.SuggestedPlate
import mg.beef.app.feature.taste.domain.SuggestionReason
import mg.beef.app.feature.taste.domain.TablePlanner
import mg.beef.app.feature.taste.domain.TasteAnswer.LOVE
import mg.beef.app.feature.taste.domain.TasteAnswer.NEVER
import mg.beef.app.feature.taste.domain.TasteEngine
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory
import mg.beef.app.feature.taste.domain.countPizzas
import mg.beef.app.feature.taste.domain.toGroupLiking
import mg.beef.app.feature.taste.domain.toTables
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedPizzaTest {
    private val cheese = pizza("3 Formaggi", 29_000, "Mozzarella, brie")
    private val ham = pizza("Prosciutto", 25_000, "Jambon")
    private val fish = pizza("Diego", 27_000, "Poisson fumé")
    private val pizzeria = place("pizzeria", cheese, ham, fish)

    private fun suggest(
        people: List<String>,
        budget: Budget?,
        place: Place = pizzeria,
        memory: TasteMemory = TasteMemory()
    ): PlaceSuggestion? {
        val request = PlaceRequest(people, budget, isShared = true)
        return TasteEngine(memory, NOW).suggestPlaces(listOf(place), request).let {
            it.fitting + it.toCheck
        }.singleOrNull()
    }

    private fun PlaceSuggestion?.names() = this?.plates.orEmpty().map { it.dish.name }

    private fun group(size: Int) = List(size) { "p$it" }

    /** Chacun mange dans une ou deux pizzas, et chaque pizza se partage à deux. */
    private fun assertFairlyShared(plates: List<SuggestedPlate>, people: List<String>) {
        assertTrue("$plates", plates.all { it.personIds.toSet().size == 2 })
        val portions = plates.flatMap { it.personIds }.groupingBy { it }.eachCount()
        assertEquals(people.toSet(), portions.keys)
        assertTrue("$portions", portions.values.all { it in 1..2 })
    }

    @Test
    fun `deux tiers de pizza par personne, à deux par pizza`() {
        mapOf(2 to 2, 3 to 2, 4 to 3, 5 to 4, 6 to 4, 7 to 5, 8 to 6, 9 to 6, 10 to 7).forEach { (size, count) ->
            val people = group(size)
            assertEquals(count, countPizzas(size))
            val plates = checkNotNull(suggest(people, Budget(1_000_000))).plates
            assertEquals("à $size", count, plates.size)
            assertFairlyShared(plates, people)
        }
    }

    @Test
    fun `une tablée ne prend jamais deux fois la même pizza`() {
        val sizes = listOf(DishSize("Moyenne", 5_000), DishSize("GM", 6_000))
        val cheap = pizza("Marinara").copy(sizes = sizes)
        assertEquals(setOf("Marinara", "Prosciutto"), suggest(Friends, null, place("p", cheap, ham)).names().toSet())
        val alone = suggest(Friends, Budget(60_000), place("p", cheap))
        assertEquals("une seule pizza à la carte : chacun la sienne", 3, alone?.plates?.size)
        assertTrue(alone?.plates.orEmpty().none { it.isShared })
    }

    @Test
    fun `à deux, une seule pizza quand le budget est serré`() {
        assertEquals(2, suggest(listOf(ANA, BEN), Budget(52_000))?.plates?.size)
        val tight = checkNotNull(suggest(listOf(ANA, BEN), Budget(51_999)))
        assertEquals(1, tight.plates.size)
        assertEquals(listOf(ANA, BEN), tight.plates.single().personIds)
        assertNull(suggest(listOf(ANA, BEN), Budget(24_999)))
    }

    @Test
    fun `par personne, le total tient dans la part de tous`() {
        val total = suggest(Friends, Budget(18_000, isPerPerson = true))?.total
        assertEquals("25 000 et 27 000 pour 54 000", PlanTotal(52_000, isExact = true), total)
        assertNull(suggest(Friends, Budget(17_000, isPerPerson = true)))
    }

    @Test
    fun `un jamais exclut le plat partagé, pas celui des autres`() {
        val never = TasteMemory(mapOf(ANA to mapOf(TasteFamily.PORK to NEVER), CLEO to mapOf(TasteFamily.PORK to LOVE)))
        val plates = checkNotNull(suggest(Friends, null, memory = never)).plates
        assertEquals(listOf(BEN, CLEO), plates.single { it.dish == ham }.personIds)
        assertTrue(ANA in plates.single { it.dish != ham }.personIds)
    }

    @Test
    fun `sans pizza commune ou sans pizza à la carte, chacun son plat`() {
        val opposed = TasteMemory(
            mapOf(ANA to mapOf(TasteFamily.PORK to NEVER), BEN to mapOf(TasteFamily.FISH to NEVER))
        )
        val found = suggest(listOf(ANA, BEN), Budget(60_000), place("p", ham, fish), opposed)
        assertEquals(listOf(listOf(ANA), listOf(BEN)), found?.plates?.map { it.personIds })
        val grill = suggest(Friends, Budget(60_000), place("grill", dish("Riz", 5_000)))
        assertEquals(listOf("Riz", "Riz", "Riz"), grill.names())
        assertEquals("seul, rien à partager", 1, suggest(listOf(ANA), Budget(60_000))?.plates?.size)
    }

    @Test
    fun `un prix manquant passe après un repas au prix connu`() {
        val unknown = pizza("Mystère", price = null)
        val priced = checkNotNull(suggest(Friends, Budget(20_000), place("p", unknown, ham, dish("Riz", 5_000))))
        assertEquals(PlanTotal(15_000, isExact = true), priced.total)
        val atLeast = checkNotNull(suggest(Friends, Budget(30_000), place("p", unknown, ham)))
        assertEquals(PlanTotal(25_000, isExact = false), atLeast.total)
        assertFairlyShared(atLeast.plates, Friends)
    }

    @Test
    fun `une personne qui mange deux pizzas aimées n'est citée qu'une fois`() {
        val love = TasteMemory(Friends.associateWith { mapOf(TasteFamily.CHEESE to LOVE) })
        val twoCheeses = place("p", cheese, pizza("Margherita", ingredients = "Mozzarella"))
        val reason = checkNotNull(suggest(Friends, null, twoCheeses, love)).reasons.first()
        assertEquals(SuggestionReason.LovedFamily(TasteFamily.CHEESE, Friends), reason)
    }

    /** La référence : toutes les pizzas, avec toutes les paires de mangeurs. */
    private fun bestByTrying(pizzas: List<PizzaOption>, people: Int, count: Int, budget: Long): Double? {
        val pairs = (0 until people).flatMap { first -> (first + 1 until people).map { first to it } }
        val portions = pizzas.flatMap { pizza -> pairs.map { pizza to it } }
        return (1..count).fold(listOf(emptyList<Pair<PizzaOption, Pair<Int, Int>>>())) { plans, _ ->
            plans.flatMap { plan -> portions.map { plan + it } }
        }
            .filter { plan -> plan.sumOf { it.first.price } <= budget }
            .filter { plan -> plan.map { it.first.dish.id }.toSet().size == count }
            .mapNotNull { plan -> plan.groupLiking(people) }
            .maxOrNull()
    }

    private fun List<Pair<PizzaOption, Pair<Int, Int>>>.groupLiking(people: Int): Double? {
        val likings = (0 until people).map { person ->
            filter { (_, pair) -> pair.first == person || pair.second == person }.map { it.first.likings[person] }
        }
        if (likings.any { it.size !in 1..2 }) return null
        return likings.map { it.average() }.toGroupLiking().takeIf { it.isFinite() }
    }

    private fun randomPizzas(random: Random, count: Int, people: Int): List<PizzaOption> = List(count) { index ->
        val dish: Dish = pizza("${index / 2}")
        val appeals = List(people) {
            // Des avis arrondis donnent beaucoup d'égalités.
            val liking = random.nextInt(-3, 4) / 3.0
            if (random.nextInt(6) == 0) null else DishAppeal(liking, isNew = true)
        }
        PizzaOption(dish, DishSize("$index", random.nextLong(1, 30) * 1_000), appeals, bonus = 0.0)
    }

    @Test
    fun `le partage trouvé est le meilleur de tous, sans dépasser le budget`() {
        repeat(300) { seed ->
            val random = Random(seed)
            val people = random.nextInt(2, 5)
            val pizzas = randomPizzas(random, random.nextInt(2, if (people == 4) 5 else 8), people)
            val budget = random.nextLong(5, 80) * 1_000
            val count = countPizzas(people)
            val table = TablePlanner(pizzas, (0 until people).toList(), count).findOptions(budget)
            val plan = GroupPlanner(listOf(table), budget).plan()?.single()
            val expected = bestByTrying(pizzas, people, count, budget)
            if (expected == null) {
                assertNull("graine $seed", plan)
            } else {
                assertEquals("graine $seed", expected, checkNotNull(plan).liking, 1e-6)
                assertTrue(plan.pizzas.sumOf { it.pizza.price } <= budget)
            }
        }
    }

    @Test
    fun `les tablées sont de trois, sans laisser personne seul`() {
        assertEquals(listOf(2), group(2).toTables().map { it.size })
        assertEquals(listOf(4), group(4).toTables().map { it.size })
        assertEquals(listOf(3, 2), group(5).toTables().map { it.size })
        assertEquals(listOf(3, 3, 4), group(10).toTables().map { it.size })
    }

    @Test
    fun `une grande carte et dix personnes restent rapides`() {
        val random = Random(7)
        val pizzas = List(80) { index ->
            val appeals = List(10) { DishAppeal(random.nextDouble(-1.0, 1.0), isNew = true) }
            PizzaOption(pizza("$index"), DishSize(price = random.nextLong(100, 400) * 100), appeals, bonus = 0.0)
        }
        val shortest = (1..5).minOf {
            measureTime {
                val tables = (0 until 10).toList().toTables()
                    .map { TablePlanner(pizzas, it, countPizzas(it.size)).findOptions(200_000) }
                GroupPlanner(tables, budget = 200_000).plan()
            }
        }
        assertTrue("$shortest", shortest.inWholeMilliseconds < 1_000)
    }
}

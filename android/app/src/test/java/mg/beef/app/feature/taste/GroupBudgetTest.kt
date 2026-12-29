package mg.beef.app.feature.taste

import kotlin.random.Random
import kotlin.time.measureTime
import mg.beef.app.feature.menu.domain.DishSize
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.taste.domain.Budget
import mg.beef.app.feature.taste.domain.DishAppeal
import mg.beef.app.feature.taste.domain.GroupPlanner
import mg.beef.app.feature.taste.domain.MealOption
import mg.beef.app.feature.taste.domain.PlaceRequest
import mg.beef.app.feature.taste.domain.PlanTotal
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteEngine
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory
import mg.beef.app.feature.taste.domain.toGroupLiking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupBudgetTest {
    private fun option(price: Long, liking: Double) = dish("$price", price).let {
        MealOption(it, it.sizes.first(), DishAppeal(liking, isNew = true, hasDoubt = false), liking)
    }

    private fun suggest(budget: Budget, vararg places: Place) =
        TasteEngine(TasteMemory(), NOW).suggestPlaces(places.toList(), PlaceRequest(Friends, budget))

    /** Essaie tous les partages : la référence contre laquelle vérifier le calcul rapide. */
    private fun bestByTrying(options: List<List<MealOption>>, budget: Long): Double? =
        options.fold(listOf(emptyList<MealOption>())) { plans, list ->
            plans.flatMap { plan -> list.map { plan + it } }
        }
            .filter { plan -> plan.sumOf { it.price } <= budget }
            .maxOfOrNull { plan -> plan.map { it.liking }.toGroupLiking() }

    @Test
    fun `le partage trouvé est le meilleur de tous`() {
        repeat(300) { seed ->
            val random = Random(seed)
            val options = List(random.nextInt(1, 5)) {
                List(random.nextInt(1, 7)) { option(random.nextLong(1, 40) * 500, random.nextDouble(-1.0, 1.0)) }
            }
            val budget = random.nextLong(5, 60) * 1_000
            val plan = GroupPlanner(options, budget).plan()
            val expected = bestByTrying(options, budget)
            if (expected == null) {
                assertNull("graine $seed", plan)
            } else {
                assertEquals("graine $seed", expected, checkNotNull(plan).map { it.liking }.toGroupLiking(), 1e-6)
                assertTrue(plan.sumOf { it.price } <= budget)
            }
        }
    }

    @Test
    fun `personne n'est sacrifié pour la moyenne des autres`() {
        val generous = listOf(option(10_000, 0.0), option(20_000, 0.5))
        val picky = listOf(option(10_000, -0.6), option(20_000, -0.15))
        val plan = checkNotNull(GroupPlanner(listOf(generous, picky), budget = 30_000).plan())
        assertEquals("le plat cher va à la personne la moins contente", listOf(10_000L, 20_000L), plan.map { it.price })
    }

    @Test
    fun `un budget pile passe, un ariary de moins non`() {
        val grill = place("grill", dish("Filet de zébu", 16_300))
        val exact = suggest(Budget(48_900), grill).fitting.single()
        assertEquals(PlanTotal(48_900, isExact = true), exact.total)
        assertTrue(suggest(Budget(48_899), grill).fitting.isEmpty())
        assertTrue(suggest(Budget(48_899), grill).toCheck.isEmpty())
    }

    @Test
    fun `un budget nul ou négatif ne donne aucun plat`() {
        val grill = place("grill", dish("Filet de zébu"))
        assertTrue(suggest(Budget(0), grill).fitting.isEmpty())
        assertTrue(suggest(Budget(-5_000), grill).fitting.isEmpty())
    }

    @Test
    fun `par personne, aucun plat ne dépasse la part de chacun`() {
        val love = answers(Triple(ANA, TasteFamily.CHEESE, TasteAnswer.LOVE))
        val grill = place("grill", dish("Riz", 5_000), dish("Raclette", 30_000))
        fun picksFor(budget: Budget) = TasteEngine(love, NOW)
            .suggestPlaces(listOf(grill), PlaceRequest(Friends, budget)).fitting.single().picks.map { it.dish.name }

        assertEquals(listOf("Raclette", "Riz", "Riz"), picksFor(Budget(60_000)))
        assertEquals(listOf("Riz", "Riz", "Riz"), picksFor(Budget(20_000, isPerPerson = true)))
    }

    @Test
    fun `la grande taille sort seulement si le budget la permet`() {
        val pizza = pizza("Pizza poulet").copy(sizes = listOf(DishSize("Moyenne", 15_000), DishSize("GM", 18_000)))
        fun sizesFor(budget: Long) =
            suggest(Budget(budget), place("grill", pizza)).fitting.single().picks.mapNotNull { it.size.label }.sorted()

        assertEquals(listOf("GM", "GM", "GM"), sizesFor(60_000))
        assertEquals(listOf("GM", "Moyenne", "Moyenne"), sizesFor(50_000))
        assertEquals(listOf("Moyenne", "Moyenne", "Moyenne"), sizesFor(45_000))
    }

    @Test
    fun `un prix manquant n'est jamais inventé`() {
        val unpriced = place("sans prix", dish("Riz", price = null))
        val mixed = place("trop cher", dish("Homard", 90_000), dish("Soupe", price = null))
        val priced = place("connu", dish("Riz", 5_000), dish("Soupe", price = null))
        val found = suggest(Budget(60_000), unpriced, mixed, priced, place("sans carte"))

        assertEquals(listOf("connu"), found.fitting.map { it.place.id })
        assertEquals(setOf("sans prix", "trop cher", "sans carte"), found.toCheck.map { it.place.id }.toSet())
        assertTrue(found.toCheck.none { it.total.isExact })
        assertTrue(found.toCheck.single { it.place.id == "sans carte" }.picks.isEmpty())
    }

    @Test
    fun `dix personnes et 120 plats restent rapides`() {
        val random = Random(7)
        val options = List(10) { List(120) { option(random.nextLong(50, 400) * 100, random.nextDouble(-1.0, 1.0)) } }
        // Le plus court de plusieurs essais : le reste mesure la charge du poste, pas le calcul.
        val shortest = (1..30).minOf { measureTime { GroupPlanner(options, budget = 150_000).plan() } }
        assertTrue("$shortest", shortest.inWholeMilliseconds < 50)
    }
}

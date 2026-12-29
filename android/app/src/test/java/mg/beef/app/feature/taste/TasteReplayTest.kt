package mg.beef.app.feature.taste

import kotlin.random.Random
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.taste.domain.EatenDish
import mg.beef.app.feature.taste.domain.TasteAnswer.LOVE
import mg.beef.app.feature.taste.domain.TasteAnswer.MEH
import mg.beef.app.feature.taste.domain.TasteEngine
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory
import org.junit.Assert.assertTrue
import org.junit.Test

private const val GOOD_NOTE = 4

/**
 * Rejoue des repas d'exemple : le dernier de chacun est caché, et le moteur classe la carte sans lui. Un plat aimé doit
 * sortir haut, un plat boudé bas. Sert à comparer deux réglages : la justesse s'affiche en cas d'échec.
 * Les plats viennent de Su e Giù, les notes sont inventées.
 */
class TasteReplayTest {
    private val card = listOf(
        pizza("Marinara", ingredients = "Tomate, ail, origan, basilic, olives"),
        pizza("Margherita", ingredients = "Tomate, mozzarella, basilic"),
        pizza("Prosciutto e Funghi", ingredients = "Tomate, mozzarella, jambon blanc, champignons"),
        pizza("Romana", ingredients = "Tomate, mozzarella, anchois, câpres"),
        pizza("3 Formaggi", ingredients = "Tomate, mozzarella, brie, fromage de saison"),
        pizza("Barrea", ingredients = "Tomate, mozzarella, viande hachée, poivrons grillés"),
        pizza("Taranto", ingredients = "Tomate, mozzarella, chorizo, poivrons"),
        pizza("Primavera", ingredients = "Tomate, aubergines et courgettes grillées"),
        pizza("Diego", ingredients = "Crème fraîche, poisson fumé, ciboulette"),
        pizza("Cremozza", ingredients = "Crème fraîche, crevettes, tomates fraîches"),
        dish("Arrabbiata", ingredients = "Sauce tomate, piment"),
        dish("Bolognaise", ingredients = "Sauce tomate, viande hachée, oignons, carottes"),
        dish("Carbonara", ingredients = "Bacon, œuf, oignons, fromage"),
        dish("Marea", ingredients = "Crème fraîche, poisson fumé, courgettes grillées"),
        dish("Siciliana", ingredients = "Sauce tomate, thon, olives"),
        dish("Calamari alla Panna", ingredients = "Crème fraîche, calamars, champignons"),
        dish("Salsa Pollo", ingredients = "Crème fraîche, poulet, fromage"),
        dish("Ortolana", ingredients = "Crème fraîche, aubergines, courgettes")
    )

    /** Du plus ancien au plus récent, un repas par mois. Le dernier est celui à deviner. */
    private val meals = mapOf(
        "poisson" to "Romana 5, Bolognaise 2, Marea 5, 3 Formaggi 3, Siciliana 4, Barrea 2, Diego 5",
        "fromage" to "Margherita 4, Siciliana 2, Prosciutto e Funghi 5, Ortolana 2, Carbonara 5, Marea 1, 3 Formaggi 5",
        "légumes" to "Primavera 5, Barrea 3, Carbonara 2, Marea 4, Salsa Pollo 2, Ortolana 5, Taranto 1",
        "viande" to "Barrea 5, Marinara 2, Bolognaise 5, Diego 3, Siciliana 2, Taranto 4, Romana 2",
        "varié" to "Margherita 4, Marea 3, Cremozza 5, Carbonara 3, Arrabbiata 2, Diego 4, Calamari alla Panna 5",
        "nouveau" to "Margherita 4, Primavera 4"
    )

    private val answers = mapOf(
        "nouveau" to mapOf(TasteFamily.VEGETABLES to LOVE, TasteFamily.PORK to MEH),
        "varié" to mapOf(TasteFamily.SEAFOOD to LOVE)
    )

    private fun historyOf(personId: String, line: String): List<EatenDish> {
        val eaten = line.split(", ")
        return eaten.mapIndexed { index, entry ->
            val dish = card.first { it.name == entry.substringBeforeLast(' ') }
            dish.eatenBy(personId, entry.substringAfterLast(' ').toInt(), daysAgo = (eaten.size - index) * 30)
        }
    }

    /** 1 si [hidden] sort à la place méritée par sa note, 0 à l'opposé. Le hasard fait un demi en moyenne. */
    private fun accuracyOf(ranked: List<Dish>, hidden: EatenDish): Double {
        val height = 1 - ranked.indexOfFirst { it.id == hidden.dish.id }.toDouble() / ranked.lastIndex
        return if (checkNotNull(hidden.taste) >= GOOD_NOTE) height else 1 - height
    }

    @Test
    fun `le moteur devine le dernier repas mieux que le hasard`() {
        val histories = meals.map { (personId, line) -> historyOf(personId, line) }
        val hidden = histories.map { it.last() }
        val engine = TasteEngine(TasteMemory(answers, histories.flatMap { it.dropLast(1) }), NOW)

        val guessed = hidden.map { last ->
            accuracyOf(engine.rankDishes(card, listOf(last.personId)).map { it.dish }, last)
        }
        val random = Random(3)
        val shuffled = List(500) { hidden.map { accuracyOf(card.shuffled(random), it) }.average() }

        // Mieux que la moyenne du hasard ne suffit pas : il faut battre presque tous ses essais.
        val beaten = shuffled.count { it < guessed.average() }
        assertTrue("moteur ${guessed.average()} $guessed, hasard ${shuffled.average()}", beaten > shuffled.size * 0.9)
    }
}

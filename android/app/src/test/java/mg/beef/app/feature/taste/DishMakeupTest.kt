package mg.beef.app.feature.taste

import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.menu.domain.DishTag
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteFamily.BEEF
import mg.beef.app.feature.taste.domain.TasteFamily.BURGER
import mg.beef.app.feature.taste.domain.TasteFamily.CHEESE
import mg.beef.app.feature.taste.domain.TasteFamily.CHICKEN
import mg.beef.app.feature.taste.domain.TasteFamily.FISH
import mg.beef.app.feature.taste.domain.TasteFamily.FRIED
import mg.beef.app.feature.taste.domain.TasteFamily.MUSHROOM
import mg.beef.app.feature.taste.domain.TasteFamily.NOODLES
import mg.beef.app.feature.taste.domain.TasteFamily.PIZZA
import mg.beef.app.feature.taste.domain.TasteFamily.PORK
import mg.beef.app.feature.taste.domain.TasteFamily.SEAFOOD
import mg.beef.app.feature.taste.domain.TasteFamily.SPICY
import mg.beef.app.feature.taste.domain.TasteFamily.SWEET
import mg.beef.app.feature.taste.domain.TasteFamily.VEGETABLES
import mg.beef.app.feature.taste.domain.readMakeup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plats repris des cartes de Su e Giù et de K-Bar Grill. */
class DishMakeupTest {
    private fun families(name: String, ingredients: String = "", section: String? = null): Set<TasteFamily> =
        Dish("d", name, ingredients = ingredients, section = section).readMakeup().families

    @Test
    fun `le nom, les ingrédients, la section et la catégorie classent un plat`() {
        val prosciutto = Dish(
            "d",
            "Prosciutto e Funghi",
            DishCategory.PIZZA,
            ingredients = "Tomate, mozzarella, jambon blanc, champignons, basilic"
        )
        assertEquals(setOf(PIZZA, CHEESE, PORK, MUSHROOM), prosciutto.readMakeup().families)
        assertEquals(setOf(NOODLES, SPICY), families("Arrabbiata", "Sauce tomate, piment", "Pasta"))
        assertEquals(setOf(NOODLES, SEAFOOD), families("Min-sao fruits de mer", section = "Plats de pâtes"))
        assertEquals(setOf(CHICKEN, FRIED), families("Tender", section = "Poulet KBG"))
        assertEquals(setOf(BEEF), families("Filet de zébu"))
        assertEquals(setOf(BEEF, CHICKEN, CHEESE, BURGER), families("Cheeseburger poulet ou zébu"))
        assertEquals(setOf(FISH), families("Tartare de poisson fumé"))
    }

    @Test
    fun `un mot trompeur ne classe pas un plat`() {
        val fruits = Dish("d", "Salade de fruits de saison", DishCategory.DESSERT).readMakeup()
        assertEquals(setOf(SWEET), fruits.families)
        assertEquals(emptySet<TasteFamily>(), families("Tacos", section = "Kebab, tacos et burgers"))
        assertFalse(PIZZA in families("Panini Su", "Salade", "Panini pan pizza"))
        assertFalse(NOODLES in families("Pâté maison"))
        assertFalse(CHEESE in families("Assiette sans fromage"))
        assertFalse(BEEF in families("Hacheuse de légumes"))
        assertTrue(VEGETABLES in families("Salade Su", "Salade, tomate, thon"))
    }

    @Test
    fun `une étiquette l'emporte sur les mots`() {
        val palermo = Dish("d", "Palermo", ingredients = "Tomate, thon, chorizo", tags = setOf(DishTag.NO_PORK))
        assertFalse(PORK in palermo.readMakeup().families)
        assertFalse(palermo.readMakeup().mayHide(PORK))

        val marinara = Dish("d", "Marinara", tags = setOf(DishTag.VEGETARIAN)).readMakeup()
        listOf(PORK, BEEF, CHICKEN, FISH, SEAFOOD).forEach { assertFalse(marinara.mayHide(it)) }
        assertTrue("un plat végétarien peut avoir du fromage", marinara.mayHide(CHEESE))
    }

    @Test
    fun `un plat mal décrit garde un doute, sauf sur ce qui se voit`() {
        val lasagnes = Dish("d", "Lasagnes").readMakeup()
        assertTrue(lasagnes.mayHide(PORK))
        assertFalse("déjà certain", lasagnes.mayHide(NOODLES))
        assertFalse(lasagnes.mayHide(PIZZA))

        val campagnola = Dish("d", "Campagnola", ingredients = "Crème fraîche, saucisses, champignons").readMakeup()
        assertTrue("saucisses de quoi ?", campagnola.mayHide(PORK))
        assertFalse("la recette est donnée", campagnola.mayHide(FISH))
    }
}

package mg.beef.app.feature.menu

import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.menu.domain.DishForm
import mg.beef.app.feature.menu.domain.DishFormError
import mg.beef.app.feature.menu.domain.DishSize
import mg.beef.app.feature.menu.domain.MenuRow
import mg.beef.app.feature.menu.domain.TypedSize
import mg.beef.app.feature.menu.domain.parsePrice
import mg.beef.app.feature.menu.domain.toChooseFrom
import mg.beef.app.feature.menu.domain.toMenuRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuTest {
    private val menu = listOf(
        Dish("eau", "Eau vive", section = "Sodas", isCounted = false),
        Dish("reine", "Reine", section = "Pizzas", isTasted = true),
        Dish("royale", "Royale", section = "Pizzas", ingredients = "Bœuf, crème fraîche"),
        Dish("glace", "Glace", section = "Desserts")
    )

    private fun List<MenuRow>.keys() = map { it.key }

    @Test
    fun `ce qui reste à goûter passe devant, les boissons sont repliées à la fin`() {
        val rows = menu.toMenuRows()

        assertEquals(
            listOf("section Pizzas", "royale", "reine", "section Desserts", "glace", "section Sodas"),
            rows.keys()
        )
        assertTrue((rows.last() as MenuRow.Section).isFoldable)
        assertEquals("eau", menu.toMenuRows(openSections = setOf("Sodas")).last().key)
    }

    @Test
    fun `la recherche ignore accents, casse et ligatures, et ouvre ce qu'elle trouve`() {
        assertEquals(listOf("section Pizzas", "royale"), menu.toMenuRows("BOEUF creme").keys())
        assertEquals(listOf("section Sodas", "eau"), menu.toMenuRows(" vive ").keys())
        assertTrue(menu.toMenuRows("sushi").isEmpty())
    }

    @Test
    fun `chaque ligne a une clé différente`() {
        val rows = (menu + Dish("x", "Sans section")).toMenuRows(openSections = setOf("Sodas"))
        assertEquals(rows.size, rows.keys().distinct().size)
    }

    @Test
    fun `un plat mal saisi dit pourquoi`() {
        val form = DishForm(name = "Calzone")
        val twoSizes = listOf(TypedSize("Petite", "5000"), TypedSize("petite", "8000"))
        assertNull(form.findError(menu))
        assertEquals(DishFormError.INVALID_NAME, form.copy(name = " ").findError(menu))
        assertEquals(DishFormError.ALREADY_KNOWN, form.copy(name = "réine ").findError(menu))
        assertEquals(DishFormError.INVALID_PRICE, form.copy(sizes = listOf(TypedSize(price = "5k"))).findError(menu))
        assertEquals(DishFormError.SIZE_NAMES, form.copy(sizes = twoSizes).findError(menu))
    }

    @Test
    fun `une correction garde ce que le formulaire ne montre pas`() {
        val known = menu[0].copy(isTasted = true, rating = 4.0, sizes = listOf(DishSize("25 cl", 3000)))

        assertEquals(known, DishForm.of(known).toDish(known.id, known))

        val changed = DishForm.of(known).copy(category = DishCategory.DRINK).toDish(known.id, known)
        assertFalse(changed.isCounted)
        assertTrue(changed.isTasted)
    }

    @Test
    fun `un prix se lit avec ses espaces`() {
        assertEquals(32_000L, parsePrice("32 000"))
        assertNull(parsePrice(""))
        assertNull(parsePrice("-5"))
        assertNull(parsePrice("100000001"))
    }

    @Test
    fun `un plat retiré ne se propose plus, sauf à qui l'a déjà choisi`() {
        val old = Dish("ancien", "Tacos poulet ou zébu", isRetired = true)
        val menu = listOf(old, Dish("poulet", "Tacos poulet"))

        assertEquals(listOf("poulet"), menu.toChooseFrom(emptySet()).map { it.id })
        assertEquals(menu, menu.toChooseFrom(setOf("ancien")))
    }
}

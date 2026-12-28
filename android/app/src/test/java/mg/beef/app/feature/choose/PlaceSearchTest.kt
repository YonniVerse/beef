package mg.beef.app.feature.choose

import mg.beef.app.feature.choose.domain.FoundPlace
import mg.beef.app.feature.choose.domain.PlaceFilter
import mg.beef.app.feature.choose.domain.PlaceSearch
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceSearchTest {
    private val here = GeoPoint(49.29, -12.27)
    private val suEGiu = Place(
        id = "su",
        name = "Su e Giù",
        type = PlaceType.RESTAURANT,
        position = here,
        servesPizza = true,
        dishes = listOf(Dish("d1", "Quatre fromages", isTasted = true), Dish("d2", "Pâté de bœuf")),
        fanIds = listOf("ben")
    )
    private val vahinee = Place("va", "La Vahinée", PlaceType.BAR, here, dishes = listOf(Dish("d3", "Pizza du bar")))
    private val pizzaNaelle = Place("na", "Pizza Naelle", PlaceType.RESTAURANT, here, aliases = listOf("Chez Naëlle"))
    private val search = PlaceSearch(listOf(vahinee, suEGiu, pizzaNaelle)) { place ->
        if (place.servesPizza) listOf("Pizzeria", "Restaurant") else listOf(place.type.code)
    }

    private fun ids(typed: String, filter: PlaceFilter = PlaceFilter()) = search.find(typed, filter).map { it.place.id }

    @Test
    fun `ni les accents, ni la casse, ni les espaces du bord ne comptent`() {
        assertEquals(listOf("su"), ids("  GIU "))
        assertEquals(listOf("va"), ids("vahinee"))
        assertEquals(listOf("na"), ids("chez naelle"))
    }

    @Test
    fun `un plat trouvé se dit, et une ligature se tape en deux lettres`() {
        assertEquals(listOf(FoundPlace(suEGiu, "Pâté de bœuf")), search.find("boeuf"))
    }

    @Test
    fun `le nom passe avant le type, et le type avant le plat`() = assertEquals(listOf("na", "su", "va"), ids("pizz"))

    @Test
    fun `sans rien taper, tout est là dans l'ordre reçu`() = assertEquals(listOf("va", "su", "na"), ids(" "))

    @Test
    fun `les filtres se cumulent entre eux et avec la recherche`() {
        assertEquals(listOf("su"), ids("", PlaceFilter(isFavorite = true)))
        assertEquals(listOf("va", "na"), ids("", PlaceFilter(isUntested = true)))
        assertEquals(listOf("na"), ids("pizz", PlaceFilter(setOf(PlaceType.RESTAURANT), isUntested = true)))
        assertTrue(ids("giu", PlaceFilter(setOf(PlaceType.BAR))).isEmpty())
    }

    @Test
    fun `une carte à finir est commencée, pas finie`() {
        assertEquals(listOf("su"), ids("", PlaceFilter(isUnfinished = true)))
        val finished = suEGiu.copy(dishes = suEGiu.dishes.map { it.copy(isTasted = true) })
        assertTrue(!PlaceFilter(isUnfinished = true).accepts(finished))
    }
}

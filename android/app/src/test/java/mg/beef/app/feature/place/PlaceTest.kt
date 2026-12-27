package mg.beef.app.feature.place

import java.io.File
import mg.beef.app.feature.place.data.parsePlaces
import mg.beef.app.feature.place.domain.Dish
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.domain.orderedFrom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceTest {
    private val embeddedJson = File("src/main/assets/places.json").readText()

    private fun placeAt(id: String, longitude: Double, dishes: List<Dish> = emptyList()) =
        Place(id, id, PlaceType.BAR, GeoPoint(longitude, 0.0), dishes = dishes)

    @Test
    fun `les lieux embarqués sont ceux du serveur`() {
        assertEquals(File("../../backend/database/data/diego-places.json").readText(), embeddedJson)
    }

    @Test
    fun `les 82 lieux se lisent, avec un identifiant unique et sans photo`() {
        val places = parsePlaces(embeddedJson)

        assertEquals(82, places.size)
        assertEquals(82, places.distinctBy { it.id }.size)
        assertTrue(places.all { it.photo == null && it.dishes.isEmpty() })
        assertTrue(places.first { it.name == "SueGiu" }.servesPizza)
    }

    @Test
    fun `les fiches vont de proche en proche`() {
        val places =
            listOf(placeAt("loin", 9.0), placeAt("ouest", -1.5), placeAt("est", 1.0), placeAt("plus à l'est", 2.0))

        assertEquals(
            listOf("est", "plus à l'est", "ouest", "loin"),
            places.orderedFrom(GeoPoint(0.0, 0.0)).map { it.id }
        )
    }

    @Test
    fun `la progression compte les plats goûtés, même sans note révélée`() {
        val place = placeAt("a", 0.0, listOf(Dish("1", "Reine", "", isTasted = true), Dish("2", "Royal", "")))

        assertEquals(1, place.tastedCount)
        assertEquals(0.5f, place.tastedShare)
        assertFalse(place.isFullyTasted)
    }

    @Test
    fun `une carte pas encore relevée n'est pas entièrement goûtée`() {
        assertFalse(placeAt("a", 0.0).isFullyTasted)
        assertEquals(0f, placeAt("a", 0.0).tastedShare)
    }

    @Test
    fun `la distance est en mètres`() {
        assertEquals(1113.2, GeoPoint(49.0, -12.0).metersTo(GeoPoint(49.0, -12.01)), 0.1)
    }
}

package mg.beef.app.feature.place

import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PlaceTest {
    private fun placeAt(id: String, longitude: Double, dishes: List<Dish> = emptyList()) =
        Place(id, id, PlaceType.BAR, GeoPoint(longitude, 0.0), dishes = dishes)

    @Test
    fun `la progression compte les plats goûtés, même sans note révélée`() {
        val place = placeAt("a", 0.0, listOf(Dish("1", "Reine", isTasted = true), Dish("2", "Royal")))

        assertEquals(1, place.tastedCount)
        assertEquals(0.5f, place.tastedShare)
        assertFalse(place.isFullyTasted)
    }

    @Test
    fun `une boisson goûtée ne fait pas avancer la carte`() {
        val dishes = listOf(Dish("1", "Reine"), Dish("2", "Eau vive", isCounted = false, isTasted = true))
        val place = placeAt("a", 0.0, dishes)

        assertEquals(0 to 1, place.tastedCount to place.countedCount)
        assertEquals(0f, place.tastedShare)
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

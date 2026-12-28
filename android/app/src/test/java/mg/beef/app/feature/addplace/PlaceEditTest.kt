package mg.beef.app.feature.addplace

import mg.beef.app.feature.addplace.domain.PlaceEdit
import mg.beef.app.feature.addplace.domain.PlaceEditError
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceEditTest {
    private val place = Place("p1", "Un", PlaceType.BAR, CityArea.center, address = "Rue Colbert")
    private val same = PlaceEdit("Un", "Rue Colbert", PlaceType.BAR, place.position)

    @Test
    fun `une page enregistrée sans rien changer rend le même lieu`() {
        val rounded = GeoPoint(place.position.longitude + 0.000001, place.position.latitude)

        assertEquals(place, same.copy(position = rounded).applyTo(place))
    }

    @Test
    fun `les espaces en trop partent et une adresse vide disparaît`() {
        val edited = same.copy(name = " Le  Deux ", address = "  ").applyTo(place)

        assertEquals("Le Deux" to null, edited.name to edited.address)
    }

    @Test
    fun `un nom vide ou un repère hors de la ville se refuse`() {
        assertNull(same.problem())
        assertEquals(PlaceEditError.INVALID_NAME, same.copy(name = " ").problem())
        assertEquals(PlaceEditError.OUT_OF_CITY, same.copy(position = GeoPoint(2.35, 48.85)).problem())
    }
}

package mg.beef.app.feature.map

import java.io.File
import mg.beef.app.feature.map.data.parseDistricts
import mg.beef.app.feature.map.domain.District
import mg.beef.app.feature.map.domain.DistrictState
import mg.beef.app.feature.map.domain.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DistrictTest {
    private val square = listOf(0.0 to 0.0, 2.0 to 0.0, 2.0 to 2.0, 0.0 to 2.0, 0.0 to 0.0)
        .map { (longitude, latitude) -> GeoPoint(longitude, latitude) }
    private val embeddedDistricts = parseDistricts(File("src/main/assets/districts.geojson").readText())

    @Test
    fun `les états s'enchaînent puis reviennent à vide`() {
        assertEquals(DistrictState.DELIVERY, DistrictState.EMPTY.next())
        assertEquals(DistrictState.ON_SITE, DistrictState.DELIVERY.next())
        assertEquals(DistrictState.EMPTY, DistrictState.ON_SITE.next())
    }

    @Test
    fun `un point est reconnu dedans ou dehors`() {
        val district = District("1", "Carré", GeoPoint(1.0, 1.0), listOf(square))

        assertTrue(district.contains(GeoPoint(1.0, 1.0)))
        assertFalse(district.contains(GeoPoint(3.0, 1.0)))
        assertFalse(district.contains(GeoPoint(-1.0, 1.0)))
    }

    @Test
    fun `les quartiers embarqués ont un identifiant unique et des contours fermés`() {
        assertEquals(23, embeddedDistricts.size)
        assertEquals(embeddedDistricts.size, embeddedDistricts.distinctBy { it.id }.size)
        assertTrue(embeddedDistricts.flatMap { it.outlines }.all { it.size > 3 && it.first() == it.last() })
    }

    @Test
    fun `chaque nom est placé dans son quartier`() {
        val misplaced = embeddedDistricts.filterNot { it.contains(it.label) }.map { it.name }

        assertEquals(emptyList<String>(), misplaced)
    }
}

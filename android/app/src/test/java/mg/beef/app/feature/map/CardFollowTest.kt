package mg.beef.app.feature.map

import mg.beef.app.feature.map.domain.CardFollow
import mg.beef.app.feature.place.domain.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Test

class CardFollowTest {
    private val follow = CardFollow(listOf(GeoPoint(0.0, 0.0), GeoPoint(2.0, 4.0), GeoPoint(2.0, 8.0)))

    @Test
    fun `le plan suit la fiche pendant le défilement`() {
        assertEquals(GeoPoint(1.0, 2.0), follow.centerAt(0.5f))
        assertEquals(GeoPoint(2.0, 6.0), follow.centerAt(1.5f))
    }

    @Test
    fun `tirer au-delà des bords ne sort pas de la liste`() {
        assertEquals(GeoPoint(0.0, 0.0), follow.centerAt(-0.3f))
        assertEquals(GeoPoint(2.0, 8.0), follow.centerAt(2.4f))
    }

    @Test
    fun `un plan déplacé à la main ne saute pas, puis rejoint la fiche suivante`() {
        follow.grab(0f, GeoPoint(10.0, 10.0))

        assertEquals(GeoPoint(10.0, 10.0), follow.centerAt(0f))
        assertEquals(GeoPoint(6.0, 7.0), follow.centerAt(0.5f))
        assertEquals(GeoPoint(2.0, 4.0), follow.centerAt(1f))
    }

    @Test
    fun `l'écart résorbé ne revient pas quand on repart en arrière`() {
        follow.grab(0f, GeoPoint(10.0, 10.0))
        follow.centerAt(1f)

        assertEquals(GeoPoint(0.0, 0.0), follow.centerAt(0f))
    }
}

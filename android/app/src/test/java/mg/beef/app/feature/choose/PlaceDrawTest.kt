package mg.beef.app.feature.choose

import kotlin.random.Random
import mg.beef.app.feature.choose.domain.DrawRequest
import mg.beef.app.feature.choose.domain.DrawSource
import mg.beef.app.feature.choose.domain.Radius
import mg.beef.app.feature.choose.domain.around
import mg.beef.app.feature.choose.domain.askedBy
import mg.beef.app.feature.choose.domain.candidatesOf
import mg.beef.app.feature.choose.domain.draw
import mg.beef.app.feature.choose.domain.drawTo
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SLIPS = 11

class PlaceDrawTest {
    private val start = GeoPoint(49.29, 0.0)

    /** Un lieu tous les 100 m vers le nord, le premier à 100 m. Le deuxième est un bar. */
    private val places = (1..6).map { step ->
        val type = if (step == 2) PlaceType.BAR else PlaceType.RESTAURANT
        Place("p$step", "Lieu $step", type, GeoPoint(49.29, step * 100 / 111_320.0))
    }

    @Test
    fun `le rayon garde les plus proches d'abord`() {
        val shuffled = places.reversed()
        assertEquals(listOf("p1", "p2"), shuffled.around(start, Radius.CLOSE).map { it.place.id })
        assertEquals(5, shuffled.around(start, Radius.WALK).size)
        assertEquals(places, shuffled.around(start, Radius.CITY).map { it.place })
    }

    @Test
    fun `les bars sortent du hasard, sauf demande ou choix à la main`() {
        val around = DrawRequest(DrawSource.AROUND, Radius.CITY)
        assertEquals(places, places.askedBy(around, start))
        assertEquals(5, places.candidatesOf(around).size)
        assertEquals(places, places.candidatesOf(around.copy(hasBars = true)))
        assertEquals(places, places.candidatesOf(DrawRequest(DrawSource.SELECTION)))
    }

    @Test
    fun `chaque source ne propose que ses lieux`() {
        val known = places.map { if (it.id == "p3") it.copy(fanIds = listOf("ben")) else it }
        fun ids(request: DrawRequest, here: GeoPoint? = start) = known.askedBy(request, here).map { it.id }
        assertEquals(listOf("p3"), ids(DrawRequest(DrawSource.FAVORITES)))
        assertEquals(listOf("p1", "p2"), ids(DrawRequest(DrawSource.AROUND, Radius.CLOSE)))
        assertEquals(emptyList<String>(), ids(DrawRequest(DrawSource.AROUND), here = null))
        assertEquals(listOf("p2", "p5"), ids(DrawRequest(DrawSource.SELECTION, selectedIds = setOf("p5", "p2"))))
    }

    @Test
    fun `un lieu fermé pour de bon n'est plus proposé, même coché`() {
        val known = places.map { if (it.id == "p1") it.copy(isClosed = true, fanIds = listOf("ben")) else it }

        assertEquals("p2", known.around(start, Radius.CITY).first().place.id)
        DrawSource.entries.forEach { source ->
            val request = DrawRequest(source, Radius.CITY, selectedIds = setOf("p1"))
            assertTrue(known.askedBy(request, start).none { it.isClosed })
        }
    }

    @Test
    fun `relancer ne redonne jamais le lieu qui vient de sortir`() {
        var previousId: String? = null
        repeat(200) { seed ->
            val winner = checkNotNull(places.take(2).draw(previousId, SLIPS, Random(seed))).winner
            assertNotEquals(previousId, winner.id)
            previousId = winner.id
        }
    }

    @Test
    fun `chaque lieu peut sortir, et deux fiches voisines sont différentes`() {
        val draws = (0 until 200).mapNotNull { places.draw(previousId = null, SLIPS, Random(it)) }
        assertEquals(places.toSet(), draws.map { it.winner }.toSet())
        draws.forEach { draw ->
            assertEquals(SLIPS, draw.slips.size)
            assertTrue(draw.slips.zipWithNext().none { (left, right) -> left == right })
        }
    }

    @Test
    fun `un gagnant déjà choisi finit le défilement, sans se répéter juste avant`() {
        val winner = places[3]
        repeat(50) { seed ->
            val draw = places.drawTo(winner, SLIPS, Random(seed))
            assertEquals(winner, draw.winner)
            assertEquals(SLIPS, draw.slips.size)
            assertTrue(draw.slips.zipWithNext().none { (left, right) -> left == right })
        }
        assertEquals(listOf(winner), listOf(winner).drawTo(winner, SLIPS, Random(0)).slips)
    }

    @Test
    fun `un seul lieu sort sans défilement, et aucun ne donne rien`() {
        assertEquals(listOf(places.first()), places.take(1).draw("p1", SLIPS, Random(0))?.slips)
        assertNull(emptyList<Place>().draw(null, SLIPS, Random(0)))
    }
}

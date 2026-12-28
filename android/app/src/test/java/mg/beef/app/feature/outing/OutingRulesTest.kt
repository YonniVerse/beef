package mg.beef.app.feature.outing

import java.time.LocalDate
import java.time.LocalTime
import mg.beef.app.feature.outing.domain.CalendarMeal
import mg.beef.app.feature.outing.domain.OutingMoment
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.outing.domain.daysToPropose
import mg.beef.app.feature.outing.domain.named
import mg.beef.app.feature.outing.domain.suggestedFor
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private val Today = LocalDate.of(2026, 12, 28)
private val Afternoon = Today.atTime(15, 10)

class OutingRulesTest {
    @Test
    fun `l'heure avance par demi-heure entre 11 h et 23 h`() {
        val evening = OutingMoment(Today.plusDays(1), LocalTime.of(22, 30))
        assertEquals(LocalTime.of(23, 0), evening.later().time)
        assertEquals(LocalTime.of(23, 0), evening.later().later().time)
        val noon = OutingMoment(Today.plusDays(1), LocalTime.of(11, 30))
        assertEquals(LocalTime.of(11, 0), noon.earlier(Afternoon).earlier(Afternoon).time)
    }

    @Test
    fun `une sortie ne se prévoit pas dans le passé`() {
        val soon = OutingMoment(Today, LocalTime.of(15, 30))
        assertEquals(soon, soon.earlier(Afternoon))
        assertEquals(soon, OutingMoment(Today.minusDays(3)).notBefore(Afternoon))

        val late = Today.atTime(23, 10)
        assertEquals(Today.plusDays(1), OutingMoment(Today).notBefore(late).day)
        assertEquals(Today.plusDays(1), daysToPropose(Today, late).first())
        assertEquals(Today, daysToPropose(Today.plusDays(1), Afternoon).first())
        assertEquals(Today.plusDays(8), daysToPropose(Today.plusDays(10), Afternoon).first())
    }

    private fun place(id: String, isFavorite: Boolean = false, isClosed: Boolean = false) = Place(
        id,
        "Chez $id",
        PlaceType.BAR,
        GeoPoint(49.0, 0.0),
        isFavorite = isFavorite,
        isClosed = isClosed,
        aliases = listOf("Épi $id")
    )

    private fun meal(placeId: String, daysAgo: Long) =
        CalendarMeal("m$placeId", placeId, placeId, Afternoon.minusDays(daysAgo), thumbnailUrl = null)

    @Test
    fun `favoris puis lieux récents, sans les lieux fermés, masqués ni les autres`() {
        val open = listOf(place("a"), place("b"), place("c", isFavorite = true), place("e"))
        val places = open + place("d", isClosed = true) + place("f", isFavorite = true).copy(isHidden = true)
        val meals = listOf(meal("b", 9), meal("e", 2), meal("d", 1), meal("c", 3))

        assertEquals(listOf("c", "e", "b"), places.suggestedFor(null, meals).map { it.id })
        assertEquals(listOf("a", "c", "e", "b"), places.suggestedFor("a", meals).map { it.id })
        assertEquals(listOf("a"), places.named("epi A").map { it.id })
        assertTrue((places.named("chez d") + places.named("chez f")).isEmpty())
        assertEquals("Celui déjà choisi reste", "f", places.suggestedFor("f", meals).first().id)
    }

    @Test
    fun `seul l'auteur annule, ou tous s'il est parti`() {
        val code = checkNotNull(InviteCode.parse("ABCD2345"))
        val members = listOf(CrewMember("u1", "Ana"), CrewMember("u2", "Ben"))
        val crew = Crew("c1", "Bande", code, isReady = true, members, selfId = "u1")
        fun outingOf(authorId: String) = PlannedOuting("s1", authorId, Afternoon, placeId = null)

        assertTrue(outingOf("u1").canCancel(crew))
        assertFalse(outingOf("u2").canCancel(crew))
        assertTrue(outingOf("parti").canCancel(crew))
        assertTrue(outingOf("u1").isDue(Today))
        assertFalse(outingOf("u1").isDue(Today.minusDays(1)))
        assertTrue("Rien n'est coché d'avance", outingOf("u1").answers.isEmpty())
    }
}

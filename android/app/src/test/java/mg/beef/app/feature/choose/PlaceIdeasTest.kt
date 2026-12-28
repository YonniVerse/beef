package mg.beef.app.feature.choose

import mg.beef.app.feature.choose.domain.findIdeas
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceIdeasTest {
    private fun place(id: String, tasted: Int, total: Int, fanCount: Int = 0) = Place(
        id = id,
        name = id,
        type = PlaceType.RESTAURANT,
        position = CityArea.center,
        dishes = (1..total).map { Dish("$id-$it", "Plat $it", isTasted = it <= tasted) },
        fanIds = (1..fanCount).map { "membre-$it" }
    )

    private fun List<Place>.ids() = map { it.id }

    @Test
    fun `la carte la plus proche d'être finie passe d'abord`() {
        val far = listOf(place("loin", 1, 20), place("presque", 21, 24))
        val places = far + listOf(place("milieu", 5, 12), place("plus", 1, 30))

        assertEquals(listOf("presque", "milieu", "loin"), places.findIdeas().toResume.ids())
    }

    @Test
    fun `à égalité, l'ordre reçu est gardé`() {
        val places = listOf(place("proche", 1, 4), place("loin", 10, 13))

        assertEquals(listOf("proche", "loin"), places.findIdeas().toResume.ids())
    }

    @Test
    fun `une carte finie, vide ou jamais entamée n'est pas à reprendre`() {
        val places = listOf(place("finie", 3, 3), place("vide", 0, 0), place("neuve", 0, 5))

        assertEquals(emptyList<String>(), places.findIdeas().toResume.ids())
    }

    @Test
    fun `sans carte entamée, on propose les lieux dont la carte est relevée`() {
        val places = listOf(place("vide", 0, 0)) + (1..4).map { place("neuf-$it", 0, 5) }

        assertEquals(listOf("neuf-1", "neuf-2", "neuf-3"), places.findIdeas().toStart.ids())
        assertEquals(emptyList<String>(), (places + place("entamé", 1, 5)).findIdeas().toStart.ids())
    }

    @Test
    fun `les envies partagées par le plus de membres passent d'abord`() {
        val places = listOf(place("un", 0, 0, 1), place("aucun", 0, 0), place("trois", 0, 0, 3), place("deux", 0, 0, 2))

        assertEquals(listOf("trois", "deux", "un"), places.findIdeas().wanted.ids())
    }

    @Test
    fun `une carte à reprendre ne se répète pas dans les envies`() {
        val places = listOf(place("entamé", 1, 5, 2), place("voulu", 0, 0, 1))

        assertEquals(listOf("voulu"), places.findIdeas().wanted.ids())
    }

    @Test
    fun `un lieu fermé n'est jamais proposé`() {
        val places = listOf(place("entamé", 1, 5, 2), place("neuf", 0, 5)).map { it.copy(isClosed = true) }
        val ideas = places.findIdeas()

        assertEquals(emptyList<String>(), (ideas.toResume + ideas.toStart + ideas.wanted).ids())
    }
}

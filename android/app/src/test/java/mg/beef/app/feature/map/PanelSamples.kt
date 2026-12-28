package mg.beef.app.feature.map

import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode

/** Une bande et ses lieux, inventés, assez nombreux pour que la liste défile. */
object PanelSamples {
    private val members = listOf(CrewMember("ana", "Ana"), CrewMember("ben", "Ben"), CrewMember("koto", "Koto"))
    val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, "ana")

    val places: List<Place> = listOf(
        place("tovo", "Chez Tovo", PlaceType.RESTAURANT, 21 to 24).copy(address = "12 rue Colbert"),
        place("quai", "Le Quai", PlaceType.BAR, 0 to 0).copy(fanIds = listOf("ben", "koto")),
        place("sorona", "Sorona", PlaceType.CAFE, 6 to 17),
        place("mora", "Mora Mora", PlaceType.STREET_FOOD, 4 to 9),
        place("vahinee", "La Vahinée du bout de la grande jetée", PlaceType.RESTAURANT, 0 to 17),
        place("zebu", "Zébu Grill", PlaceType.FAST_FOOD, 8 to 8).copy(fanIds = listOf("ben"))
    ) + (1..8).map { place("table-$it", "Table $it", PlaceType.entries[it % PlaceType.entries.size], 0 to it) }

    /** Les mêmes, avant le premier repas. */
    val untouched: List<Place> = places.map { place ->
        place.copy(dishes = place.dishes.map { it.copy(isTasted = false) }, fanIds = emptyList())
    }

    /** [tasted] : nombre de plats goûtés, puis nombre de plats. */
    private fun place(id: String, name: String, type: PlaceType, tasted: Pair<Int, Int>) = Place(
        id = id,
        name = name,
        type = type,
        position = CityArea.center.let { GeoPoint(it.longitude, it.latitude + name.length * LATITUDE_STEP) },
        dishes = (1..tasted.second).map { Dish("$id-$it", "Plat $it", isTasted = it <= tasted.first) }
    )

    private const val LATITUDE_STEP = 0.0004
}

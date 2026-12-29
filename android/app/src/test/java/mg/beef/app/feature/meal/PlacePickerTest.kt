package mg.beef.app.feature.meal

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.map.PanelSamples
import mg.beef.app.feature.meal.ui.AddedPlace
import mg.beef.app.feature.meal.ui.PlacePicker
import mg.beef.app.feature.meal.ui.RecordMealExits
import mg.beef.app.feature.meal.ui.RecordMealScreen
import mg.beef.app.feature.meal.ui.RecordMealViewModel
import mg.beef.app.feature.meal.ui.RecordStart
import mg.beef.app.feature.meal.ui.SpotPicker
import mg.beef.app.feature.order.MemoryOrders
import mg.beef.app.feature.place.MemoryPlaces
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.domain.Spot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val ADD = "Ajouter un lieu"
private const val SEARCH = "Chercher un nom"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w360dp-h740dp-mdpi")
class PlacePickerTest {
    @get:Rule
    val screen = ScreenRule()
    private val events = mutableListOf<String>()
    private val places = (1..30).map { Place("p$it", "Table $it", PlaceType.BAR, CityArea.center) }

    private fun show() = screen.show {
        PlacePicker(places, here = null, onClose = { }, onAdd = { events += "ajout $it" }, onPick = { events += it })
    }

    @Test
    fun `un lieu absent s'ajoute sans quitter le choix du lieu`() {
        show()
        assertTrue("Visible sans défiler", screen.isShown(ADD))

        screen.tap(ADD)
        screen.tap("Table 1")

        assertEquals(listOf("ajout ", "p1"), events)
    }

    @Test
    fun `une recherche sans résultat propose ce nom, et lui seul`() {
        show()
        screen.type(SEARCH, "Chez Bema ")

        assertTrue(screen.isShown("Aucun nom ne ressemble à « Chez Bema »."))
        assertFalse(ADD in screen.texts())
        screen.tap("Ajouter « Chez Bema »")
        assertEquals(listOf("ajout Chez Bema"), events)
    }

    @Test
    fun `un lieu ajouté pendant la saisie devient celui du repas`() {
        val crew = PanelSamples.crew
        val viewModel = RecordMealViewModel(MemoryDrafts(), MemoryPlaces(), MemoryOrders(), { null }) { 5_000 }
        val start = RecordStart("p1", isChosen = false, memberIds = crew.members.map { it.id }.toSet())
        val exits = RecordMealExits({ }, { }, { }, onAddPlace = { events += "ajout $it" })
        var added by mutableStateOf<AddedPlace?>(null)
        screen.show { RecordMealScreen(start, places, crew, exits, viewModel, added) }
        screen.settle()
        screen.tap("Lieu, Table 1, changer")
        screen.tap(ADD)

        added = AddedPlace("p7", onTaken = { events += "pris" })
        screen.settle()

        assertEquals(listOf("ajout ", "pris"), events)
        assertTrue(screen.texts().toString(), screen.texts().any { "Table 7" in it })
        assertFalse(ADD in screen.texts())
    }

    @Test
    fun `un endroit de livraison ne s'ajoute pas comme un lieu`() {
        val spot = Spot("s1", "Place Joffre", emptyList(), CityArea.center)
        screen.show { SpotPicker(listOf(spot), here = null, onClose = { }, onPick = { }) }
        screen.type(SEARCH, "Telma")

        assertFalse(screen.texts().toString(), screen.texts().any { it.startsWith("Ajouter") })
    }
}

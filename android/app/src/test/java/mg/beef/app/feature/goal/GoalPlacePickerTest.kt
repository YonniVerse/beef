package mg.beef.app.feature.goal

import android.app.Application
import android.graphics.Color
import mg.beef.app.core.ui.PhotoCreditsScreen
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.goal.ui.GoalPlacePicker
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val CLEAR = "Vider la recherche"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp-mdpi")
class GoalPlacePickerTest {
    @get:Rule
    val screen = ScreenRule()
    private val place = Place("p1", "Le Lieu", PlaceType.BAR, CityArea.center, dishes = listOf(Dish("d1", "Reine")))

    private fun show() = screen.show { GoalPlacePicker(listOf(place), selectedId = null, onPick = { }) }

    @Test
    fun `un lieu sans photo montre son initiale`() {
        show()

        val row = screen.boundsOf("Le Lieu").center.y.toInt()
        val drawn = screen.draw()
        val thumbnail = (15..50).flatMap { x -> (row - 10..row + 25).map { y -> drawn.getPixel(x, y) } }
        assertTrue(Color.WHITE in thumbnail)
    }

    @Test
    fun `la croix vide la recherche, et n'est là que s'il y a de quoi vider`() {
        show()
        assertFalse(screen.isDescribed(CLEAR))
        screen.type("Quel restaurant", "introuvable")
        assertFalse("Le Lieu" in screen.texts())

        screen.tap(CLEAR)

        assertTrue("Le Lieu" in screen.texts())
        assertFalse(screen.isDescribed(CLEAR))
    }

    @Test
    fun `la licence d'une photo se lit à côté de sa source`() {
        screen.show { PhotoCreditsScreen(onClose = { }) }

        assertEquals(screen.boundsOf("Voir sur Wikimedia Commons").center.y, screen.boundsOf("CC0").center.y, 1f)
    }
}

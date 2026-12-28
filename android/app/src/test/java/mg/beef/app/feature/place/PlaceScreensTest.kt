package mg.beef.app.feature.place

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.choose.domain.PlaceDraw
import mg.beef.app.feature.choose.ui.DrawStage
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceContact
import mg.beef.app.feature.place.domain.PlaceOrigin
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.ui.PlaceActions
import mg.beef.app.feature.place.ui.PlaceCard
import mg.beef.app.feature.place.ui.PlaceEdits
import mg.beef.app.feature.place.ui.PlaceScreen
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val BUTTON_HEIGHT = 58

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp-mdpi")
class PlaceScreensTest {
    @get:Rule
    val screen = ScreenRule()
    private val place = Place("p1", "Le Lieu", PlaceType.RESTAURANT, CityArea.center)
    private val members = listOf(CrewMember("ana", "Ana"))
    private val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, "ana")

    /** Couleur du bouton, juste à gauche de son texte. */
    private fun recordButtonColor(place: Place): Int {
        val edits = PlaceEdits(onDish = { }, onPlace = { })
        val actions = PlaceActions({ }, { }, edits, { }, { }, { })
        screen.show { PlaceScreen(place, crew, hasOrder = false, actions) }
        val text = screen.boundsOf("Ajouter un repas ici")
        return screen.draw().getPixel(text.left.toInt() - 10, text.center.y.toInt())
    }

    @Test
    fun `noter un repas est l'action principale d'un lieu ouvert`() =
        assertEquals(Color.White.toArgb(), recordButtonColor(place))

    @Test
    fun `noter un repas passe au second plan dans un lieu fermé`() =
        assertNotEquals(Color.White.toArgb(), recordButtonColor(place.copy(isClosed = true)))

    private val menu = listOf(
        Dish("a", "Achards", section = "Entrées", isTasted = true),
        Dish("s", "Soupe", section = "Entrées"),
        Dish("c", "Coco", section = "Plats", isTasted = true, rating = 4.0)
    )
    private val known = place.copy(
        dishes = menu,
        contact = PlaceContact(phone = "+261 32 00 000 00", openingHours = "Tous les jours"),
        origin = PlaceOrigin(isVerified = true)
    )

    private fun show(place: Place, hasOrder: Boolean = false) {
        val actions = PlaceActions({ }, { }, PlaceEdits(onDish = { }, onPlace = { }), { }, { }, { })
        screen.show { PlaceScreen(place, crew, hasOrder, actions) }
    }

    @Test
    @Config(qualifiers = "w393dp-h1600dp-mdpi")
    fun `l'avancée vient sous le nom, puis les plats, puis le téléphone et les horaires`() {
        show(known)

        val lines = listOf(
            "Vérifié", "2 plats goûtés sur 3", "Entrées, 1 sur 2", "Soupe", "Achards", "Plats, 1 sur 1", "Coco",
            "Appeler le +261 32 00 000 00", "Horaires"
        )
        assertEquals(lines, screen.texts().filter { it in lines })
        assertEquals("Seulement ce qui est goûté", 1, screen.texts().count { it == "Goûté" })
        assertFalse("À goûter" in screen.texts())
        assertTrue("4,0" in screen.texts())
    }

    @Test
    fun `chaque lieu garde sa mention`() {
        val mentions = mapOf(
            known.copy(origin = PlaceOrigin(isPending = true)) to "En attente de validation, visible par ta bande",
            known.copy(isHidden = true) to "Retiré du plan. Vos anciens repas restent là.",
            known.copy(isClosed = true) to "Fermé définitivement. Restaurant"
        )

        mentions.forEach { (shown, mention) ->
            show(shown)
            assertTrue(screen.texts().toString(), mention in screen.texts())
        }
    }

    @Test
    fun `le chrono tient à côté de l'action principale`() {
        show(known)

        assertEquals(screen.boundsOf("Ajouter un repas ici").center.y, screen.boundsOf("Chrono").center.y, 1f)
    }

    @Test
    fun `en grand texte, le chrono passe dessous`() {
        RuntimeEnvironment.setFontScale(2f)
        show(known)

        assertTrue(screen.boundsOf("Chrono").top > screen.boundsOf("Ajouter un repas ici").bottom)
    }

    private fun showCard(place: Place) = screen.show { PlaceCard(place, crew, false, { }, { }) }

    @Test
    fun `sans photo, la fiche est basse et n'écrit que le nom`() {
        showCard(place.copy(photo = "https://x/a"))
        val withPhoto = screen.boundsOf("Le Lieu").top
        showCard(place)

        assertTrue(screen.boundsOf("Le Lieu").top < withPhoto - 100)
        assertFalse("Pas d'initiale", "L" in screen.texts())
    }

    @Test
    fun `en grand texte, un long nom prend deux lignes sur la fiche`() {
        RuntimeEnvironment.setFontScale(2f)
        showCard(place)
        val short = screen.heightOf("Le Lieu")
        val name = "Restaurant du Grand Hôtel de la Baie"
        showCard(place.copy(name = name))

        assertTrue(screen.heightOf(name) > short * 3 / 2)
    }

    @Test
    fun `« Relancer » se voit en entier après le tirage`() {
        screen.show { DrawStage(PlaceDraw(listOf(place)), crew, { }, { }, { }, { }) }
        screen.tap("Touche pour passer")

        val seen = screen.boundsOf("Voir le lieu").center.y
        val again = screen.boundsOf("Relancer").center.y
        assertTrue("$seen puis $again", again - seen >= 2 * BUTTON_HEIGHT)
        assertTrue("$again", again + BUTTON_HEIGHT / 2 <= screen.draw().height)
    }
}

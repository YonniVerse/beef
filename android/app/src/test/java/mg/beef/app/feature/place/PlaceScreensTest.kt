package mg.beef.app.feature.place

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.choose.domain.PlaceDraw
import mg.beef.app.feature.choose.ui.DrawStage
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.menu.domain.DishSize
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceContact
import mg.beef.app.feature.place.domain.PlaceOrigin
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.place.ui.ForYouViewModel
import mg.beef.app.feature.place.ui.PlaceActions
import mg.beef.app.feature.place.ui.PlaceEdits
import mg.beef.app.feature.place.ui.PlaceScreen
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.taste.MemoryTastes
import mg.beef.app.feature.taste.domain.EatenDish
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory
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

    private val tastes = MemoryTastes()

    private fun forYou() = ForYouViewModel(tastes, { 0 }, Dispatchers.Unconfined)

    /** Couleur du bouton, juste à gauche de son texte. */
    private fun recordButtonColor(place: Place): Int {
        val edits = PlaceEdits(onDish = { }, onPlace = { })
        val actions = PlaceActions({ }, { }, edits, { }, { }, { })
        screen.show { PlaceScreen(place, crew, hasOrder = false, actions, tastes = forYou()) }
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
        screen.show { PlaceScreen(place, crew, hasOrder, actions, tastes = forYou()) }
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

    private val pizzas = listOf("Bambino", "Capricciosa", "Diavola", "Genova", "Marinara").map {
        Dish(it, it, DishCategory.PIZZA, listOf(DishSize(price = 19_000)), ingredients = "Tomate")
    }
    private val italian = place.copy(dishes = pizzas + Dish("riz", "Riz", ingredients = "Riz"))

    private fun love(vararg families: TasteFamily) {
        tastes.memory.value = TasteMemory(mapOf("ana" to families.associateWith { TasteAnswer.LOVE }))
    }

    @Test
    @Config(qualifiers = "w393dp-h1600dp-mdpi")
    fun `« Pour toi » montre trois plats au plus, avec leur raison et leur prix`() {
        love(TasteFamily.PIZZA)
        show(italian)

        val texts = screen.texts()
        assertEquals(3, texts.count { it.startsWith("Tu aimes les pizzas. 19") })
        assertTrue(texts.indexOf("Pour toi") < texts.indexOfFirst { it.startsWith("Autres plats") })
        assertEquals("Le plat garde aussi sa place dans la carte", 2, texts.count { it == "Bambino" })
    }

    @Test
    @Config(qualifiers = "w393dp-h1600dp-mdpi")
    fun `sans goût qui corresponde, pas de « Pour toi »`() {
        show(italian)
        assertFalse("Pour toi" in screen.texts())

        love(TasteFamily.SWEET)
        show(italian)
        assertFalse("Pour toi" in screen.texts())
    }

    @Test
    @Config(qualifiers = "w393dp-h1600dp-mdpi")
    fun `une recherche cache « Pour toi »`() {
        love(TasteFamily.PIZZA)
        show(italian.copy(dishes = italian.dishes + (1..8).map { Dish("s$it", "Soupe $it") }))
        assertTrue("Pour toi" in screen.texts())

        screen.type("Chercher dans la carte", "Bambino")

        assertFalse("Pour toi" in screen.texts())
        assertTrue("Bambino" in screen.texts())
    }

    @Test
    @Config(qualifiers = "w393dp-h1600dp-mdpi")
    fun `« Pour toi » écarte ce que j'ai mal noté et dit quand la carte se tait`() {
        val disliked = pizzas.first()
        val unknown = Dish("x", "Pizza du chef", DishCategory.PIZZA)
        val answers = mapOf(TasteFamily.PIZZA to TasteAnswer.LOVE, TasteFamily.PORK to TasteAnswer.NEVER)
        val eaten = listOf(EatenDish("ana", disliked, "p1", eatenAt = 0, taste = 1))
        tastes.memory.value = TasteMemory(mapOf("ana" to answers), eaten)
        show(place.copy(dishes = listOf(disliked, unknown)))

        assertEquals(1, screen.texts().count { it == "Bambino" })
        assertTrue("Tu aimes les pizzas. La carte ne dit pas tout ce qu'il y a dedans." in screen.texts())
    }

    @Test
    fun `chaque lieu garde sa mention`() {
        val mentions = mapOf(
            known.copy(origin = PlaceOrigin(isPending = true)) to "En attente de validation, visible par ton groupe",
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

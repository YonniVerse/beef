package mg.beef.app.feature.meal

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.core.content.ContextCompat
import mg.beef.app.R
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.meal.ui.PickedValue
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val ICON_SIZE = 24
private const val VISIBLE_ALPHA = 128
private const val MAX_EMPTY_DIAGONAL = 2
private const val MIN_TOUCH_HEIGHT_PX = 48

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp-mdpi")
class EditIconTest {
    @get:Rule
    val screen = ScreenRule()

    @Test
    fun `le crayon d'édition reste d'un seul tenant de la pointe à la gomme`() {
        val drawable = checkNotNull(ContextCompat.getDrawable(RuntimeEnvironment.getApplication(), R.drawable.ic_edit))
        val bitmap = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, ICON_SIZE, ICON_SIZE)
        drawable.draw(Canvas(bitmap))

        val occupied = (0 until ICON_SIZE).flatMap { y ->
            (0 until ICON_SIZE).filter { x -> Color.alpha(bitmap.getPixel(x, y)) >= VISIBLE_ALPHA }
                .map { x -> x + (ICON_SIZE - 1 - y) }
        }.toSortedSet()

        assertTrue("Icône vide", occupied.isNotEmpty())
        val longestGap = (occupied.first()..occupied.last()).fold(0 to 0) { (best, current), slice ->
            if (slice in occupied) best to 0 else maxOf(best, current + 1) to current + 1
        }.first

        assertTrue(
            "Le crayon est coupé par un vide de $longestGap tranches diagonales ($occupied)",
            longestGap <= MAX_EMPTY_DIAGONAL
        )
    }

    @Test
    fun `le lieu choisi garde sa cible tactile et affiche l'icône à droite`() {
        var picked = false
        val longName = "Chez le grand restaurant traditionnel de la baie de Diego Suarez"
        screen.show { PickedValue("Lieu", longName, "À choisir") { picked = true } }

        val label = "Lieu, $longName, changer"
        val semantics = screen.semanticsOf(label)
        assertTrue(SemanticsActions.OnClick in semantics)
        val bounds = screen.boundsOf(label)
        assertTrue("Cible trop petite : ${bounds.height}", bounds.height >= MIN_TOUCH_HEIGHT_PX)

        val textBounds = screen.boundsOf(longName)
        val drawn = screen.draw()
        val background = drawn.getPixel(bounds.right.toInt() - 4, bounds.center.y.toInt())
        val iconPixels = (textBounds.right.toInt() until bounds.right.toInt()).any { x ->
            (bounds.top.toInt() until bounds.bottom.toInt()).any { y -> drawn.getPixel(x, y) != background }
        }
        assertTrue("Icône d'édition absente à droite du nom du lieu", iconPixels)

        screen.tap(label)
        assertTrue(picked)
    }
}

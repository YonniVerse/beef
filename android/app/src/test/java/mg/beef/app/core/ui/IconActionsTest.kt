package mg.beef.app.core.ui

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import mg.beef.app.feature.choose.ui.OtherWays
import mg.beef.app.feature.menu.domain.MenuRow
import mg.beef.app.feature.menu.ui.MenuSectionRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Les icônes ajoutées aux actions libellées restent décoratives et préservent les interactions. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp")
class IconActionsTest {
    @get:Rule
    val screen = ScreenRule()

    @Test
    fun `les façons de choisir gardent leurs libelles et leurs actions`() {
        var aroundCount = 0
        var drawCount = 0
        var budgetCount = 0
        screen.show { OtherWays({ aroundCount++ }, { drawCount++ }, { budgetCount++ }) }

        screen.tap("Autour de moi")
        screen.tap("Au hasard")
        screen.tap("Avec un budget")

        assertEquals(listOf(1, 1, 1), listOf(aroundCount, drawCount, budgetCount))
    }

    @Test
    fun `une section de carte repliable annonce son etat et bascule proprement`() {
        var isOpen by mutableStateOf(false)
        screen.show {
            Column {
                val section = MenuRow.Section(
                    name = "Boissons",
                    dishCount = 3,
                    isFoldable = true,
                    isOpen = isOpen,
                    progress = null
                )
                MenuSectionRow(section, ColorPair.BODY.foreground, onToggle = { isOpen = !isOpen })
            }
        }

        assertTrue(screen.isShown("Voir les 3 lignes"))
        screen.tap("Voir les 3 lignes")
        assertTrue(isOpen)
        assertTrue(screen.isShown("Replier"))
    }
}

package mg.beef.app.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import mg.beef.app.core.ui.theme.ColorTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TEXT = 4.5f
private const val GRAPHIC = 3f

class ContrastTest {
    private val palettes = ColorTheme.entries.flatMap { theme ->
        listOf("${theme.label} clair" to theme.palette(false), "${theme.label} sombre" to theme.palette(true))
    }

    /** Teintes les plus claires que [tintOf] puisse rendre, pour des photos de toutes les couleurs. */
    private val lightestTints = listOf(
        Color.White,
        Color.Red,
        Color.Green,
        Color.Blue,
        Color.Yellow,
        Color.Cyan,
        Color.Magenta,
        Color.Gray
    ).map { tintOf(intArrayOf(it.toArgb())) }

    @Test
    fun `la formule donne les rapports connus`() {
        assertEquals(21f, contrast(Color.Black, Color.White), 0.01f)
        assertEquals(4.48f, contrast(Color(0xFF777777), Color.White), 0.01f)
    }

    @Test
    fun `chaque couple atteint son contraste minimal dans tous les thèmes, en clair et en sombre`() {
        val tooWeak = palettes.flatMap { (theme, palette) ->
            ColorPair.entries.mapNotNull { pair ->
                val ratio = contrast(pair.foregroundOf(palette), pair.backgroundOf(palette))
                if (ratio < pair.minimumContrast) "$pair en $theme : %.2f".format(ratio) else null
            }
        }

        assertEquals(emptyList<String>(), tooWeak)
    }

    @Test
    fun `la couleur d'une photo est assombrie pour un texte blanc`() {
        lightestTints.forEach { assertReadable(it, TINT_CONTRAST) }
    }

    @Test
    fun `la teinte suit les pixels colorés, pas la nappe blanche`() {
        val tint = tintOf(IntArray(9) { Color.White.toArgb() } + Color.Red.toArgb())

        assertTrue(tint.toHex(), tint.red > 2 * tint.green)
    }

    @Test
    fun `le texte reste lisible sur une photo blanche assombrie`() {
        lightestTints.forEach { tint ->
            assertReadable(tint.copy(alpha = SCRIM_ALPHA_AT_TEXT).compositeOver(Color.White), TEXT)
        }
    }

    @Test
    fun `le texte et les boutons de l'album se lisent sur une photo blanche`() {
        listOf(ALBUM_SCRIM_ALPHA_AT_TEXT, ALBUM_SCRIM_BOTTOM_ALPHA).forEach { alpha ->
            assertReadable(HomeVeil.backdrop.copy(alpha = alpha).compositeOver(Color.White), TEXT)
        }
        val bottom = HomeVeil.backdrop.copy(alpha = ALBUM_SCRIM_BOTTOM_ALPHA).compositeOver(Color.White)
        assertReadable(TintedPage.selectedTab.compositeOver(bottom), TEXT)
    }

    @Test
    fun `les éléments posés sur une page teintée restent lisibles`() {
        lightestTints.forEach { tint ->
            assertReadable(TintedPage.track.compositeOver(tint), GRAPHIC)
            assertReadable(TintedPage.selectedTab.compositeOver(washOf(tint)), TEXT)
            assertReadable(TintedPage.selectedTab.compositeOver(tint), TEXT)
        }
        assertTrue(contrast(TintedPage.buttonText, TintedPage.button) >= TEXT)
    }

    @Test
    fun `la part gagnée se détache du fond et du reste de la barre`() {
        (lightestTints + PlaceTones.all).forEach { tint ->
            assertTrue(contrast(TintedPage.gained, TintedPage.track.compositeOver(tint)) >= GRAPHIC)
        }
    }

    @Test
    fun `les fonds des lieux sans photo et des initiales portent un texte blanc`() {
        PlaceTones.all.forEach { assertReadable(it, TINT_CONTRAST) }
        MemberColors.forEach { assertReadable(it, TEXT) }
    }

    @Test
    fun `le voile de l'accueil est plus clair en bas que la maquette et reste lisible sur du blanc`() {
        assertTrue(HomeVeil.BOTTOM_ALPHA < HomeVeil.MOCKUP_BOTTOM_ALPHA)
        assertReadable(HomeVeil.scrim.copy(alpha = HomeVeil.MID_ALPHA).compositeOver(Color.White), TEXT)
        assertReadable(HomeVeil.scrim.copy(alpha = HomeVeil.BOTTOM_ALPHA).compositeOver(Color.White), TEXT)
        assertTrue(contrast(HomeVeil.mark, HomeVeil.backdrop) >= GRAPHIC)
    }

    private fun assertReadable(background: Color, minimum: Float) {
        val ratio = contrast(TintedPage.text, background)
        assertTrue("${background.toHex()} : $ratio", ratio >= minimum)
    }
}

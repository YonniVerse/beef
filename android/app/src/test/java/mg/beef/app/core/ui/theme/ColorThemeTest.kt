package mg.beef.app.core.ui.theme

import mg.beef.app.core.ui.BeefPalette
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.toHex
import org.junit.Assert.assertEquals
import org.junit.Test

class ColorThemeTest {
    /** Relevées avant l'arrivée des autres thèmes : ce que « Classique » montre ne doit jamais bouger. */
    private val classicPairs = mapOf(
        false to mapOf(
            ColorPair.BODY to "#111113 sur #FFFFFF",
            ColorPair.SECONDARY to "#5C5C63 sur #FFFFFF",
            ColorPair.FIELD to "#111113 sur #F2F2F4",
            ColorPair.SECONDARY_FIELD to "#5C5C63 sur #F2F2F4",
            ColorPair.BUTTON to "#FFFFFF sur #111113",
            ColorPair.SELECTED to "#FFFFFF sur #111113",
            ColorPair.DESTROY to "#C42A11 sur #F2F2F4",
            ColorPair.PROGRESS to "#CF2E14 sur #E3E3E8",
            ColorPair.TASTED_SPOT to "#CF2E14 sur #F6F4EF",
            ColorPair.TASTED_SPOT_RING to "#CF2E14 sur #FFFFFF",
            ColorPair.SPOT to "#77777F sur #F6F4EF",
            ColorPair.PLACE_NAME to "#111113 sur #F6F4EF",
            ColorPair.ROAD_NAME to "#55555C sur #F6F4EF",
            ColorPair.ROAD_NAME_ON_ROAD to "#55555C sur #FFFFFF"
        ),
        true to mapOf(
            ColorPair.BODY to "#F5F5F7 sur #1C1C1F",
            ColorPair.SECONDARY to "#B4B4BC sur #1C1C1F",
            ColorPair.FIELD to "#F5F5F7 sur #2C2C31",
            ColorPair.SECONDARY_FIELD to "#B4B4BC sur #2C2C31",
            ColorPair.BUTTON to "#1C1C1F sur #F5F5F7",
            ColorPair.SELECTED to "#1C1C1F sur #F5F5F7",
            ColorPair.DESTROY to "#FF8A73 sur #2C2C31",
            ColorPair.PROGRESS to "#F0553A sur #3A3A40",
            ColorPair.TASTED_SPOT to "#F0553A sur #232326",
            ColorPair.TASTED_SPOT_RING to "#F0553A sur #1C1C1F",
            ColorPair.SPOT to "#9A9AA2 sur #232326",
            ColorPair.PLACE_NAME to "#F5F5F7 sur #232326",
            ColorPair.ROAD_NAME to "#C4C4CC sur #232326",
            ColorPair.ROAD_NAME_ON_ROAD to "#C4C4CC sur #3A3A40"
        )
    )

    /** Encre, papier, goûté, mer, terre, parc, rue, bord de rue, nom de rue, lieu. */
    private val classicMap = mapOf(
        false to listOf(
            "#111113", "#FFFFFF", "#CF2E14", "#BFDFEA", "#F6F4EF",
            "#D3E6C9", "#FFFFFF", "#D9D6CD", "#55555C", "#77777F"
        ),
        true to listOf(
            "#F5F5F7", "#1C1C1F", "#F0553A", "#16242B", "#232326",
            "#26362A", "#3A3A40", "#18181A", "#C4C4CC", "#9A9AA2"
        )
    )

    private fun BeefPalette.shown(pair: ColorPair) =
        "${pair.foregroundOf(this).toHex()} sur ${pair.backgroundOf(this).toHex()}"

    @Test
    fun `Classique garde les couleurs d'avant, dans l'app et sur le plan`() {
        classicPairs.forEach { (isDark, expected) ->
            val palette = ColorTheme.CLASSIC.palette(isDark)

            assertEquals(expected, expected.mapValues { (pair, _) -> palette.shown(pair) })
            assertEquals(classicMap[isDark], palette.mapTokens().values.toList())
        }
    }

    @Test
    fun `agir, goûter et détruire gardent chacun leur couleur`() {
        val confused = ColorTheme.entries.filter { theme ->
            listOf(false, true).map(theme::palette).any { setOf(it.button, it.tasted, it.danger).size < 3 }
        }

        assertEquals(emptyList<ColorTheme>(), confused)
    }

    @Test
    fun `sans choix ou avec un thème retiré, Beef prend Braise`() {
        assertEquals(ColorTheme.EMBER, ColorTheme.named(null))
        assertEquals(ColorTheme.EMBER, ColorTheme.named("RETIRED"))
        ColorTheme.entries.forEach { assertEquals(it, ColorTheme.named(it.name)) }
    }

    @Test
    fun `chaque thème a son nom`() {
        val names = ColorTheme.entries.map { it.label }.filter { it.isNotBlank() }

        assertEquals(ColorTheme.entries.size, names.toSet().size)
    }
}

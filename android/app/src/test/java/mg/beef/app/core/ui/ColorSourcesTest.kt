package mg.beef.app.core.ui

import androidx.compose.ui.graphics.Color
import java.io.File
import mg.beef.app.core.ui.theme.ColorTheme
import mg.beef.app.feature.map.ui.fillStyleTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Aucune couleur ne doit vivre en double sans qu'un test voie l'écart. */
class ColorSourcesTest {
    private val hexColor = Regex("#[0-9A-Fa-f]{6}")
    private val style = File("src/main/assets/style.json").readText()

    @Test
    fun `le style de la carte ne contient que des jetons connus`() {
        assertFalse(hexColor.containsMatchIn(style))
        ColorTheme.entries.flatMap { listOf(it.palette(false), it.palette(true)) }
            .forEach { assertFalse("{{" in fillStyleTokens(style, it)) }
    }

    @Test
    fun `les couleurs lues avant Compose suivent la palette`() {
        assertEquals(windowColors(isDark = false), readColors("values"))
        assertEquals(windowColors(isDark = true), readColors("values-night"))
    }

    @Test
    fun `aucun autre fichier Kotlin ne déclare de couleur`() {
        val offenders = File("src/main/java").walk()
            .filter { it.extension == "kt" && it.name !in setOf("BeefPalette.kt", "ColorTheme.kt") }
            .filter { "Color(0x" in it.readText() }
            .map { it.name }

        assertEquals(emptyList<String>(), offenders.toList())
    }

    /** Le fond est celui du thème par défaut. Le logo garde son rouge dans tous les thèmes. */
    private fun windowColors(isDark: Boolean): Map<String, String> = mapOf(
        "paper" to ColorTheme.DEFAULT.palette(isDark).paper,
        "red" to ColorTheme.CLASSIC.palette(isDark).tasted
    ).mapValues { (_, color: Color) -> color.toHex() }

    private fun readColors(folder: String): Map<String, String> = Regex("""<color name="(\w+)">(#\w+)</color>""")
        .findAll(File("src/main/res/$folder/colors.xml").readText())
        .associate { it.groupValues[1] to it.groupValues[2] }
        .minus("launcher_background")
}

package mg.beef.app.core.ui

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test

private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
private val BRAND_MARKS = setOf("ic_mark.xml", "ic_launcher_foreground.xml")

/** Chaque icône d'interface suit la grille, le trait et la teinte d'`ic_copy.xml`. */
class IconsTest {
    @Test
    fun `toutes les icones ont la meme grille et la meme epaisseur de trait`() {
        val icons = File("src/main/res/drawable").listFiles()
            .orEmpty()
            .filter { it.extension == "xml" && it.name.startsWith("ic_") && it.name !in BRAND_MARKS }
            .sortedBy { it.name }
        val drift = icons.mapNotNull { file -> file.driftReason() }

        assertEquals(emptyList<String>(), drift)
    }

    private fun File.driftReason(): String? {
        val root = DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(this)
            .documentElement
        val expectedGrid = listOf("24dp", "24dp", "24", "24")
        val actualGrid = listOf("width", "height", "viewportWidth", "viewportHeight")
            .map { root.getAttributeNS(ANDROID_NS, it) }
        if (actualGrid != expectedGrid) return "$name: grille $actualGrid"
        val paths = root.getElementsByTagName("path")
        var issue: String? = null
        for (index in 0 until paths.length) {
            val element = paths.item(index) as org.w3c.dom.Element
            val strokeWidth = element.getAttributeNS(ANDROID_NS, "strokeWidth")
            val strokeColor = element.getAttributeNS(ANDROID_NS, "strokeColor")
            if (strokeWidth != "2" || strokeColor != "@android:color/white") {
                issue = "$name: trait $strokeWidth / $strokeColor"
                break
            }
        }
        return issue
    }
}

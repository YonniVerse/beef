package mg.beef.app.feature.update

import java.io.File
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.update.ui.LicenseScreen
import mg.beef.app.feature.update.ui.LicenseText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w393dp-h786dp")
class LicenseScreenTest {
    @get:Rule
    val screen = ScreenRule()

    @Test
    fun `chaque licence est fournie avec l app`() {
        LicenseText.entries.forEach { license ->
            assertTrue(license.name, license.readParagraphs(RuntimeEnvironment.getApplication()).size > 2)
        }
    }

    @Test
    fun `la licence de Beef est celle du depot`() {
        val bundled = RuntimeEnvironment.getApplication().assets.open("licences/AGPL-3.0.txt").bufferedReader()

        assertEquals(File("../../LICENSE").readText(), bundled.use { it.readText() })
    }

    @Test
    fun `la page montre le texte sans les coupures de ligne du fichier`() {
        screen.show { LicenseScreen(LicenseText.MAPLIBRE, { }) }

        assertTrue(screen.isShown("BSD 2-Clause License"))
        assertTrue(screen.isShown("Copyright (c) 2014-2020 Mapbox"))
        assertTrue(screen.texts().none { "\n" in it })
    }
}

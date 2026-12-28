package mg.beef.app.feature.session.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h600dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MemberFacesTest {
    @get:Rule
    val screen = ScreenRule()

    @get:Rule
    val folder = TemporaryFolder()
    private var members by mutableStateOf(listOf(CrewMember("ana", "Ana")))
    private val crew get() =
        Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, "ana")

    private fun photo(color: Int): String {
        val file = folder.newFile("$color.png")
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file.toURI().toString()
    }

    private fun show(vararg shown: CrewMember) = screen.show {
        MemberFaces(shown.toList(), crew, Modifier.padding(20.dp), size = 80.dp)
    }

    private fun centerColor(): Int = screen.draw().getPixel(60, 60)

    @Test
    fun `la photo choisie remplace l'initiale, et TalkBack lit le nom`() {
        members = listOf(CrewMember("ana", "Ana", photo(Color.GREEN)))
        show(CrewMember("ana", "Ana"))

        assertEquals(Color.GREEN, centerColor())
        assertFalse("A" in screen.texts())
        assertTrue(screen.isDescribed("Ana"))
    }

    @Test
    fun `une photo introuvable laisse l'initiale`() {
        members = listOf(CrewMember("ana", "Ana", File(folder.root, "absente.png").toURI().toString()))
        show(CrewMember("ana", "Ana"))

        assertEquals(listOf("A"), screen.texts())
    }

    @Test
    fun `un ancien membre n'a jamais de photo`() {
        show(CrewMember("x", "Ancien membre", photo(Color.GREEN)))

        assertEquals(listOf("A"), screen.texts())
    }

    @Test
    fun `la photo reste le temps que sa nouvelle adresse réponde, et part avec un retrait`() {
        val local = CrewMember("ana", "Ana", photo(Color.GREEN))
        members = listOf(local)
        show(local)

        members = listOf(local.copy(photo = File(folder.root, "pas-encore.png").toURI().toString()))
        screen.settle()
        assertEquals(Color.GREEN, centerColor())

        members = listOf(local.copy(photo = null))
        screen.settle()
        assertEquals(listOf("A"), screen.texts())
    }
}

package mg.beef.app.feature.profile

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import java.io.File
import mg.beef.app.core.domain.GalleryCopies
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.meal.FakePhotoImports
import mg.beef.app.feature.meal.ui.PhotoImportViewModel
import mg.beef.app.feature.profile.domain.PhotoFrame
import mg.beef.app.feature.profile.ui.IdentityActions
import mg.beef.app.feature.profile.ui.ProfileActions
import mg.beef.app.feature.profile.ui.ProfileScreen
import mg.beef.app.feature.profile.ui.ProfileUiState
import mg.beef.app.feature.profile.ui.SettingsActions
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.ui.SessionUiState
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

private const val CHANGE = "Changer la photo"
private const val EDIT = "Modifier"
private const val REMOVE = "Retirer la photo"
private const val USE = "Utiliser cette photo"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfilePhotoScreenTest {
    @get:Rule
    val screen = ScreenRule()

    @get:Rule
    val folder = TemporaryFolder()
    private var self by mutableStateOf(CrewMember("ana", "Ana"))
    private val imports by lazy {
        FakePhotoImports().apply { folder = this@ProfilePhotoScreenTest.folder.root.path }
    }
    private val viewModel by lazy { PhotoImportViewModel(SavedStateHandle(), imports) }
    private val sent = mutableListOf<Pair<String, PhotoFrame>>()
    private var removalCount = 0

    private fun show() {
        val identity = IdentityActions({ }, { id, frame -> sent += id to frame }, { removalCount++ })
        val actions = ProfileActions({ }, identity, SettingsActions({ _, _ -> }, { }, { }, { }, { }, { }), { }, { })
        screen.show {
            val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, listOf(self), "ana")
            val session = SessionUiState(Session.InCrew(crew))
            ProfileScreen(
                crew,
                session,
                ProfileUiState(),
                CrewActions({
                }, { }, { }, { }),
                actions,
                imports = viewModel
            )
        }
    }

    private fun pick(id: String) {
        File(folder.root, "$id.jpg").outputStream().use {
            Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
        }
        viewModel.import(listOf(id))
        screen.settle()
    }

    @Test
    fun `ma pastille ou le bouton ouvrent le choix, sans rien à retirer si je n'ai pas de photo`() {
        listOf(true, false).forEach { isFromFace ->
            show()
            if (!isFromFace) screen.tap(EDIT)
            // Sans photo, la pastille porte la même description que le bouton.
            screen.tap(CHANGE)

            assertTrue(listOf("Prendre une photo", "En choisir une").all(screen::isShown))
            assertFalse(REMOVE in screen.texts())
        }
    }

    @Test
    fun `avec une photo, la pastille l ouvre en grand et permet d en changer`() {
        val file = folder.newFile("ana.png")
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.GREEN)
        }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        self = self.copy(photo = file.toURI().toString())
        show()

        screen.tap("Voir la photo de Ana")
        assertTrue(screen.isDescribed("Fermer"))
        screen.tap(CHANGE)
        assertTrue(listOf("Prendre une photo", "En choisir une").all(screen::isShown))
    }

    @Test
    fun `une photo choisie se retire`() {
        self = self.copy(photo = "file:/absente.jpg")
        show()
        screen.tap(EDIT)
        screen.tap(CHANGE)
        screen.tap(REMOVE)

        assertEquals(1, removalCount)
        assertFalse(REMOVE in screen.texts())
    }

    @Test
    fun `la photo se cadre avec les boutons avant de partir`() {
        show()
        screen.tap(CHANGE)
        pick("f1")
        assertTrue(screen.isDescribed("Ta photo dans le cercle"))

        screen.tap("Plus : Taille")
        screen.tap("Déplacer vers la gauche")
        assertTrue(sent.isEmpty())
        screen.tap(USE)

        val (id, frame) = sent.single()
        assertEquals("f1" to Triple(344, 80, 640), id to Triple(frame.left, frame.top, frame.side))
        assertTrue("Le profil revient", screen.isShown(EDIT))
    }

    @Test
    fun `renoncer au cadrage efface la copie et ne change rien`() {
        show()
        pick("f1")
        screen.tap("Fermer")

        assertEquals(listOf("f1"), imports.deleted)
        assertTrue(sent.isEmpty() && screen.isShown(EDIT))
    }

    @Test
    fun `la question de la galerie se pose aussi pour cette photo`() {
        imports.galleryCopies = GalleryCopies.UNDECIDED
        File(folder.root, "prise.jpg").writeText("")
        show()
        viewModel.importCapture()
        screen.settle()

        screen.tap("Garder dans la galerie")
        assertEquals(1 to false, imports.copyCount to imports.hasCapture)
    }

    @Test
    fun `une photo qui attend son envoi le dit`() {
        show()
        assertFalse("Ta photo attend son envoi." in screen.texts())

        self = self.copy(isPhotoWaiting = true)
        screen.settle()
        assertTrue(screen.isShown("Ta photo attend son envoi."))
    }
}

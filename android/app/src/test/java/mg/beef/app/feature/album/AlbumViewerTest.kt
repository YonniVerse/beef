package mg.beef.app.feature.album

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import java.io.File
import java.time.LocalDateTime
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.core.ui.contrast
import mg.beef.app.feature.album.domain.AlbumPhoto
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.album.ui.AlbumViewer
import mg.beef.app.feature.album.ui.ExportState
import mg.beef.app.feature.album.ui.PhotoActions
import mg.beef.app.feature.album.ui.rememberPhotoOpening
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val READABLE = 4.5f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp-mdpi")
class AlbumViewerTest {
    @get:Rule
    val screen = ScreenRule()

    @get:Rule
    val folder = TemporaryFolder()
    private val members = listOf(CrewMember("ana", "Ana"))
    private val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, "ana")

    /** Une photo toute blanche, plus haute que l'écran : elle passe derrière tout le texte. */
    private fun whitePhoto(): String {
        val file = folder.newFile("blanche.png")
        val bitmap = Bitmap.createBitmap(393, 786, Bitmap.Config.ARGB_8888).apply { eraseColor(-1) }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file.toURI().toString()
    }

    @Test
    fun `la légende et l'erreur se lisent sur une photo blanche`() {
        val photo = whitePhoto()
        val eatenAt = LocalDateTime.of(2026, 12, 12, 19, 30)
        val meal =
            MealPhotos("m1", "Le Lieu", eatenAt, listOf(AlbumPhoto("f1", "m1", "ana", photo, photo, isMine = true)))
        val actions = PhotoActions(onSave = { }, onDelete = { }, exportOf = { ExportState.FAILED })
        screen.show {
            val opening = rememberPhotoOpening()
            LaunchedEffect(Unit) { opening.open("f1") }
            AlbumViewer(meal, crew, opening, actions)
        }
        val drawn = screen.draw()

        listOf("Le Lieu", "Photo 1 sur 1, ajoutée par toi", screen.texts().single { "pas pu être" in it }).forEach {
            val text = screen.boundsOf(it)
            // Juste à gauche des lettres : le fond, sans elles.
            val background = Color(drawn.getPixel(text.left.toInt() - 4, text.top.toInt() + 2))
            assertTrue("$it sur $background", contrast(Color.White, background) >= READABLE)
        }
    }
}

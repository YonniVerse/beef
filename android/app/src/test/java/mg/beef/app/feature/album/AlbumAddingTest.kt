package mg.beef.app.feature.album

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.EveryoneAte
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.PhotoPayload
import mg.beef.app.core.data.line
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.Received
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.core.sync.SyncStore
import mg.beef.app.feature.album.data.RoomAlbumRepository
import mg.beef.app.feature.meal.MealPhone
import mg.beef.app.feature.meal.domain.MAX_PHOTOS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Une photo ajoutée se voit tout de suite, et attend le réseau dans la file. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class AlbumAddingTest {
    @get:Rule
    val rule = ServerRule()
    private val phone by lazy { MealPhone(rule) }
    private val album by lazy { RoomAlbumRepository(rule.database, phone.meals, rule.photos, rule.scheduler) }

    private fun meal(id: String = "m1") = runBlocking { album.meals().first().single { it.mealId == id } }

    private fun add(vararg ids: String) = runBlocking { album.add("m1", ids.toList()) }

    @Test
    fun `sans réseau, la photo est déjà dans l'album et le dit`() {
        phone.start(mealJson("m1", photoIds = listOf("f1")))
        assertEquals(MAX_PHOTOS - 1, meal().photoRoom)
        add("ici")

        assertEquals(listOf("f1" to true, "ici" to false), meal().photos.map { it.id to it.isSent })
        assertTrue(meal().photos.last().isMine)
        assertEquals(rule.photos.fileOf("ici").toURI().toString(), meal().photos.last().thumbnail)
        assertEquals(MAX_PHOTOS - 2, meal().photoRoom)
        assertEquals("Même compte que la page du repas", phone.meal().photos.size, meal().photos.size)
    }

    @Test
    fun `on n'ajoute rien à un repas où l'on n'était pas, ni à un repas plein`() {
        phone.start(
            mealJson("m1", people = EveryoneAte.drop(1)),
            mealJson("m2", photoIds = List(MAX_PHOTOS) { "f$it" })
        )

        assertEquals(0 to 0, meal("m1").photoRoom to meal("m2").photoRoom)
    }

    @Test
    fun `dire « J'y étais » ouvre l'ajout sans attendre le réseau`() {
        phone.start(mealJson("m1", people = EveryoneAte.drop(1)))
        runBlocking { phone.edits.setPresence("m1", isPresent = true) }

        assertEquals(MAX_PHOTOS, meal().photoRoom)
    }

    @Test
    fun `une photo retirée avant son envoi ne part jamais`() {
        phone.start(mealJson("m1"))
        add("ici")
        runBlocking { album.delete(meal().photos.single()) }

        assertTrue(meal().photos.isEmpty())
        assertTrue(phone.waiting().isEmpty())
    }

    @Test
    fun `une photo retirée pendant son envoi est aussi retirée du serveur`() {
        phone.start(mealJson("m1"))
        add("ici")
        val entry = phone.waiting().single()
        runBlocking {
            album.delete(meal().photos.single())
            val photo = PhotoPayload("f9", "u1", "https://x/f9", "https://x/o")
            SyncStore(rule.database).onSent(entry, Received.Photo("m1", photo))
        }
        assertTrue(meal().photos.isEmpty())
        assertEquals(EntryKind.DELETE_PHOTO to "f9", phone.waiting().single().let { it.kind to it.subjectId })

        phone.answerPage()
        rule.answer(204)
        assertEquals(SyncOutcome.DONE, phone.sync())
        assertEquals("DELETE /photos/f9", phone.requests().last().line())
        assertNull(phone.refusal())
        assertFalse(meal().photos.any())
    }

    @Test
    fun `le refus d'une photo déjà retirée ne se dit pas`() {
        phone.start(mealJson("m1"))
        add("ici")
        val entry = phone.waiting().single()
        runBlocking {
            album.delete(meal().photos.single())
            SyncStore(rule.database).onRefused(entry, ApiResult.Refused("too_many_photos"))
        }

        assertNull(phone.refusal())
    }
}

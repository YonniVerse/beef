package mg.beef.app.feature.album

import android.app.Application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.line
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.album.data.RoomAlbumRepository
import mg.beef.app.feature.meal.MealPhone
import mg.beef.app.feature.outing.data.RoomOutingRepository
import mg.beef.app.feature.place.data.RoomPlaceRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Ma photo effacée disparaît partout, et revient si le serveur refuse. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class AlbumSendingTest {
    @get:Rule
    val rule = ServerRule()
    private val phone by lazy { MealPhone(rule) }
    private val album by lazy { RoomAlbumRepository(rule.database, phone.meals, rule.photos, rule.scheduler) }
    private val outings by lazy { RoomOutingRepository(rule.database, rule.scheduler) }
    private val places by lazy { RoomPlaceRepository(rule.database, rule.scheduler, Dispatchers.Unconfined) }
    private val mine = mealJson("m1", photoIds = listOf("f1")).replace(""""id":"f1","authorId":"u2"""", MY_PHOTO)

    @Before
    fun receivePhoto() = phone.start(mine)

    private suspend fun photo() = album.meals().first().single().photos.singleOrNull()

    private fun shown(): List<String?> = runBlocking {
        listOf(
            photo()?.thumbnail,
            outings.calendarMeals().first().single().thumbnailUrl,
            places.places.first().single().photo,
            phone.meal("m1").photos.singleOrNull()?.thumbnail
        )
    }

    private fun delete() = runBlocking { album.delete(checkNotNull(photo())) }

    @Test
    fun `ma photo disparaît partout et une réception ne la ramène pas`() {
        assertEquals(List(4) { "https://x/f1" }, shown())
        delete()
        assertEquals(List(4) { null }, shown())

        phone.answerPage("meals" to listOf(mine))
        rule.answer(503)
        assertEquals(SyncOutcome.RETRY_LATER, phone.sync())
        assertEquals(List(4) { null }, shown())

        phone.requests()
        phone.answerPage()
        rule.answer(204)
        assertEquals(SyncOutcome.DONE, phone.sync())
        assertEquals("DELETE /photos/f1", phone.requests().last().line())
        assertEquals(List(4) { null }, shown())
    }

    @Test
    fun `un refus rend la photo et le dit`() {
        delete()
        phone.answerPage()
        phone.refuse(403, "not_photo_author")
        assertEquals(SyncOutcome.DONE, phone.sync())

        assertEquals(List(4) { "https://x/f1" }, shown())
        val refusal = phone.refusal()
        assertEquals(EntryKind.DELETE_PHOTO to "p1", refusal?.kind to refusal?.label)
    }

    @Test
    fun `une photo déjà effacée ailleurs n'est pas une erreur`() {
        delete()
        phone.answerPage()
        phone.refuse(404, "photo_not_found")
        assertEquals(SyncOutcome.DONE, phone.sync())

        assertEquals(List(4) { null }, shown())
        assertNull(phone.refusal())
    }

    @Test
    fun `la photo d'une autre personne ne s'efface pas`() {
        phone.answerPage("meals" to listOf(mealJson("m1", photoIds = listOf("f1"))))
        phone.sync()
        delete()

        assertTrue(phone.waiting().isEmpty())
    }

    private companion object {
        const val MY_PHOTO = """"id":"f1","authorId":"$USER_ID""""
    }
}

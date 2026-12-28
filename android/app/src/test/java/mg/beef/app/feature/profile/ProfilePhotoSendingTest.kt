package mg.beef.app.feature.profile

import android.app.Application
import android.graphics.Bitmap
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.crewJson
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.profileJson
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.profile.data.RoomProfileRepository
import mg.beef.app.feature.profile.domain.PersonName
import mg.beef.app.feature.profile.domain.PhotoFrame
import mg.beef.app.feature.session.data.AccountStore
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.Session
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val RECEIPT = """{"public_id":"beef/profiles/u1/x","version":7,"format":"jpg","signature":"s"}"""
private const val OLD = "https://x/ancienne"
private const val NEW = "https://x/nouvelle"

/** Ma photo, du choix hors ligne à la réponse d'un serveur simulé. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfilePhotoSendingTest {
    @get:Rule
    val phone = ServerRule()
    private val repository by lazy {
        RoomProfileRepository(phone.database, phone.entryApi.profile, phone.photos, phone.scheduler)
    }
    private val synchronizer by lazy { phone.synchronizer { 0 } }

    @Before
    fun receive() {
        runBlocking {
            phone.database.syncState().save(SyncStateEntity(USER_ID))
            phone.tokens.save("jeton")
        }
        answerPage()
        assertEquals(SyncOutcome.DONE, sync())
        phone.receivedRequests()
    }

    private fun sync() = runBlocking { synchronizer.run() }

    private fun answerPage() {
        val crew = crewJson(photos = mapOf(USER_ID to OLD, "u2" to "https://x/ben"))
        phone.answer(200, PageJson("k", crew = crew).toString())
    }

    private fun answerUpload() {
        phone.answer(
            200,
            """{"data":{"uploadUrl":"${phone.server.url("/cloudinary")}","fields":{"api_key":"k"},"expiresAt":"x"}}"""
        )
        phone.answer(200, RECEIPT)
    }

    private fun member(id: String): CrewMember {
        val session = runBlocking { AccountStore(phone.database, phone.photos).observe(flowOf("jeton")).first() }
        return (session as Session.InCrew).crew.members.first { it.id == id }
    }

    private fun me() = member(USER_ID)

    private fun choose(id: String) {
        val file = phone.photos.fileOf(id).apply { parentFile?.mkdirs() }
        val photo = Bitmap.createBitmap(600, 900, Bitmap.Config.ARGB_8888)
        file.outputStream().use { photo.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        runBlocking { repository.changePhoto(USER_ID, id, PhotoFrame(600, 900)) }
    }

    private fun localFiles(): List<File> = phone.photos.fileOf("x").parentFile?.listFiles().orEmpty().toList()

    private fun pendingKinds() = runBlocking { phone.database.pending.ofKinds(EntryKind.entries).map { it.kind } }

    @Test
    fun `les photos reçues sont celles de chacun`() {
        assertEquals(OLD to "https://x/ben", me().photo to member("u2").photo)
        assertFalse(me().isPhotoWaiting)
    }

    @Test
    fun `hors ligne, ma photo se voit tout de suite et attend, même après une réception`() {
        choose("f1")

        val shown = checkNotNull(me().photo)
        assertTrue(shown, shown.startsWith("file:") && me().isPhotoWaiting)
        assertEquals("La photo d'origine ne reste pas", 1, localFiles().size)

        answerPage()
        phone.answer(503)
        assertEquals(SyncOutcome.RETRY_LATER, sync())
        assertEquals(shown to true, me().photo to me().isPhotoWaiting)
    }

    @Test
    fun `une fois partie, elle prend l'adresse du serveur et sa copie s'efface`() {
        choose("f1")
        answerPage()
        answerUpload()
        phone.answer(200, profileJson(photo = NEW))
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(
            listOf("GET /sync", "POST /profile/photo/signature", "POST /cloudinary", "PUT /profile/photo"),
            phone.receivedRequests()
        )
        assertEquals(NEW to false, me().photo to me().isPhotoWaiting)
        assertEquals(emptyList<File>(), localFiles())
    }

    @Test
    fun `une panne après l'envoi reprend sans renvoyer la photo`() {
        choose("f1")
        answerPage()
        answerUpload()
        phone.answer(503)
        assertEquals(SyncOutcome.RETRY_LATER, sync())
        phone.receivedRequests()

        answerPage()
        phone.answer(200, profileJson(photo = NEW))
        assertEquals(SyncOutcome.DONE, sync())
        assertEquals(listOf("GET /sync", "PUT /profile/photo"), phone.receivedRequests())
    }

    @Test
    fun `une photo refusée le dit et rend l'ancienne`() {
        choose("f1")
        answerPage()
        answerUpload()
        phone.answer(422, """{"code":"invalid_photo_proof","message":""}""")
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(OLD to false, me().photo to me().isPhotoWaiting)
        val refusal = runBlocking { phone.database.syncState().observeFirstRefusal().first() }
        assertEquals(EntryKind.SET_SELF_PHOTO, refusal?.kind)
    }

    @Test
    fun `une photo illisible le dit aussi`() {
        runBlocking { repository.changePhoto(USER_ID, "absente", PhotoFrame(10, 10)) }

        assertEquals(OLD, me().photo)
        val refusal = runBlocking { phone.database.syncState().observeFirstRefusal().first() }
        assertEquals(EntryKind.SET_SELF_PHOTO, refusal?.kind)
    }

    @Test
    fun `seul le dernier choix part, photo ou retrait`() {
        choose("f1")
        choose("f2")
        assertEquals(listOf(EntryKind.SET_SELF_PHOTO), pendingKinds())
        assertEquals(1, localFiles().size)

        runBlocking { repository.removePhoto(USER_ID) }
        assertEquals(listOf(EntryKind.REMOVE_SELF_PHOTO), pendingKinds())
        assertNull(me().photo)
        assertFalse(me().isPhotoWaiting)

        answerPage()
        phone.answer(200, profileJson())
        assertEquals(SyncOutcome.DONE, sync())
        assertEquals(listOf("GET /sync", "DELETE /profile/photo"), phone.receivedRequests())
        assertNull(me().photo)
    }

    @Test
    fun `le service de photos en panne laisse partir le reste`() {
        choose("f1")
        runBlocking { repository.rename(USER_ID, checkNotNull(PersonName.parse("Anja"))) }
        answerPage()
        phone.answer(503)
        phone.answer(200, profileJson("Anja", photo = OLD))
        assertEquals(SyncOutcome.RETRY_LATER, sync())

        assertEquals(listOf(EntryKind.SET_SELF_PHOTO), pendingKinds())
        assertEquals("Anja" to true, me().name to me().isPhotoWaiting)
    }
}

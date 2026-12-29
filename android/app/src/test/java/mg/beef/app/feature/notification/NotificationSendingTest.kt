package mg.beef.app.feature.notification

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.api.toEpochMillis
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.dishJson
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.notificationJson
import mg.beef.app.core.data.outingJson
import mg.beef.app.core.data.placeJson
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.notification.data.RoomNotificationRepository
import mg.beef.app.feature.notification.domain.NotificationTarget
import mg.beef.app.feature.notification.ui.NotificationActions
import mg.beef.app.feature.notification.ui.NotificationsScreen
import mg.beef.app.feature.outing.data.RoomOutingRepository
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val OUTING = "Mardi 5 janvier à 19 h 00, à «\u00A0p1\u00A0»."

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class NotificationSendingTest {
    @get:Rule
    val phone = ServerRule()

    @get:Rule
    val screen = ScreenRule()
    private var now = "2026-12-20T10:00:00+03:00".toEpochMillis()
    private val repository by lazy { RoomNotificationRepository(phone.database, phone.scheduler) { now } }
    private val synchronizer by lazy { phone.synchronizer { 0 } }

    @Before
    fun receive() {
        runBlocking {
            phone.database.syncState().save(SyncStateEntity(USER_ID))
            phone.tokens.save("jeton")
        }
        val lists = mapOf(
            "places" to listOf(placeJson("p1")),
            "menuItems" to listOf(dishJson("d1")),
            "meals" to listOf(mealJson("m1")),
            "notifications" to listOf(
                notificationJson("n1"),
                notificationJson("n2", "member_joined", "u2", occurredAt = "2026-12-13T20:00:00+03:00"),
                notificationJson("n3", "futur", "x", occurredAt = "2026-12-14T20:00:00+03:00")
            )
        )
        phone.answer(200, PageJson("k", lists = lists).toString())
        assertEquals(SyncOutcome.DONE, sync())
        phone.receivedRequests()
    }

    private fun sync() = runBlocking { synchronizer.run() }

    private fun answerPage(vararg notifications: String, deletedMealIds: List<String> = emptyList()) = phone.answer(
        200,
        PageJson("k", lists = mapOf("notifications" to notifications.toList()), deletedMealIds = deletedMealIds)
            .toString()
    )

    private fun notifications() = runBlocking { repository.notifications.first() }

    private fun unread() = notifications().filter { !it.isRead }.map { it.id }

    @Test
    fun `la plus récente vient d'abord, un type inconnu se tait, et le repas s'ouvre`() {
        assertEquals(listOf("n2", "n1"), unread())
        assertEquals(listOf(NotificationTarget.Crew, NotificationTarget.Meal("m1")), notifications().map { it.target })
    }

    private fun receiveOuting(vararg outings: String, cancelledIds: List<String> = emptyList()) {
        val notice = notificationJson("n5", "outing_proposed", "s1", occurredAt = "2026-12-15T20:00:00+03:00")
        val lists = mapOf("outings" to outings.toList(), "notifications" to listOf(notice))
        phone.answer(200, PageJson("k", lists = lists, cancelledOutingIds = cancelledIds).toString())
        assertEquals(SyncOutcome.DONE, sync())
    }

    private fun outingNotice() = notifications().single { it.id == "n5" }

    @Test
    fun `une notification de sortie ouvre la sortie, puis plus rien une fois annulée`() {
        receiveOuting(outingJson("s1"))
        assertEquals(NotificationTarget.Outing("s1"), outingNotice().target)

        receiveOuting(cancelledIds = listOf("s1"))
        assertNull(outingNotice().target)
        assertTrue(texts().toString(), "$OUTING Elle n'est plus prévue." in texts())
    }

    @Test
    fun `une notification nomme le lieu que le téléphone connaît`() {
        receiveOuting(outingJson("s1"))

        assertTrue(texts().toString(), OUTING in texts())
        assertTrue(texts().toString(), "Elles sont avec le repas du 12 décembre à «\u00A0p1\u00A0»." in texts())
    }

    @Test
    fun `une annulation dit de quelle sortie elle parle, même arrivée après elle`() {
        receiveOuting(outingJson("s1"))
        receiveOuting(cancelledIds = listOf("s1"))
        answerPage(notificationJson("n6", "outing_cancelled", "s1", occurredAt = "2026-12-16T20:00:00+03:00"))
        assertEquals(SyncOutcome.DONE, sync())

        val texts = texts()
        assertTrue(texts.toString(), "Ben a annulé une sortie" in texts)
        assertEquals("Proposée puis annulée", 2, texts.count { it == "$OUTING Elle n'est plus prévue." })
    }

    @Test
    fun `une sortie annulée s'oublie avec sa dernière notification`() {
        receiveOuting(outingJson("s1"))
        receiveOuting(cancelledIds = listOf("s1"))
        val kept = { runBlocking { phone.database.plans().outing("s1") } }

        runBlocking { repository.forgetOld() }
        assertEquals("s1", kept()?.id)

        now = "2027-04-01T10:00:00+03:00".toEpochMillis()
        runBlocking { repository.forgetOld() }
        assertNull(kept())
    }

    private fun texts(): List<String> {
        val members = listOf(CrewMember(USER_ID, "Ana"), CrewMember("u2", "Ben"))
        val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, USER_ID)
        val shown = notifications()
        screen.show { NotificationsScreen(shown, crew, now, NotificationActions({ }, { }, { }, { })) }
        return screen.texts()
    }

    @Test
    fun `une sortie annulée ici hors ligne ne s'ouvre déjà plus`() {
        receiveOuting(outingJson("s1"))
        runBlocking { RoomOutingRepository(phone.database, phone.scheduler).cancel("s1") }

        assertNull(outingNotice().target)
    }

    @Test
    fun `une sortie close par un repas ouvre ce repas`() {
        receiveOuting(outingJson("s1", mealId = "m1"))

        assertEquals(NotificationTarget.Meal("m1"), outingNotice().target)
        assertEquals("2027-01-05T19:00:00+03:00".toEpochMillis(), outingNotice().subjectAt)
    }

    @Test
    fun `lue hors ligne, elle le reste malgré une réception, puis part`() {
        runBlocking {
            repository.markRead("n1")
            repository.markRead("n1")
        }
        assertEquals(listOf("n2"), unread())
        answerPage(notificationJson("n1"))
        phone.answer(503)
        assertEquals(SyncOutcome.RETRY_LATER, sync())
        assertEquals(listOf("n2"), unread())
        phone.receivedRequests()

        answerPage()
        phone.answer(204)
        assertEquals(SyncOutcome.DONE, sync())
        assertEquals(listOf("GET /sync", "PUT /notifications/n1/read"), phone.receivedRequests())
        assertEquals(listOf("n2"), unread())
    }

    @Test
    fun `tout marquer comme lu envoie une seule demande et laisse non lue la suivante`() {
        runBlocking {
            repository.markRead("n1")
            repository.markAllRead()
        }
        assertEquals(emptyList<String>(), unread())
        answerPage(notificationJson("n4", "member_joined", "u2"))
        phone.answer(204)
        assertEquals(SyncOutcome.DONE, sync())

        phone.server.takeRequest()
        val sent = phone.server.takeRequest()
        assertEquals("""{"lastId":"n3"}""", sent.body?.utf8())
        assertEquals(listOf("n4"), unread())
        assertEquals(0, runBlocking { phone.database.outbox().count() })
    }

    @Test
    fun `une notification effacée chez le serveur s'efface sans avis`() {
        runBlocking { repository.markRead("n1") }
        answerPage()
        phone.answer(404, """{"code":"notification_not_found","message":""}""")
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(listOf("n2"), notifications().map { it.id })
        assertNull(runBlocking { phone.database.syncState().observeFirstRefusal().first() })
    }

    @Test
    fun `les notifications d'un repas supprimé partent avec lui`() {
        answerPage(deletedMealIds = listOf("m1"))
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(listOf("n2"), notifications().map { it.id })
    }

    @Test
    fun `après 90 jours, elles s'effacent du téléphone`() {
        now = "2027-03-13T10:00:00+03:00".toEpochMillis()
        assertEquals(listOf("n2"), notifications().map { it.id })

        runBlocking { repository.forgetOld() }

        now = 0
        assertEquals(listOf("n2"), notifications().map { it.id })
    }
}

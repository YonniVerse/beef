package mg.beef.app.feature.notification

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.service.notification.StatusBarNotification
import androidx.core.content.getSystemService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import mg.beef.app.feature.notification.data.PhoneAlerts
import mg.beef.app.feature.notification.data.PushNotices
import mg.beef.app.feature.notification.data.createNoticeChannels
import mg.beef.app.feature.notification.data.readNoticeIds
import mg.beef.app.feature.notification.domain.Notification as Notice
import mg.beef.app.feature.notification.domain.NotificationRepository
import mg.beef.app.feature.notification.domain.NotificationTarget
import mg.beef.app.feature.notification.domain.NotificationType
import mg.beef.app.feature.notification.domain.VisiblePage
import mg.beef.app.feature.order.MemoryOrders
import mg.beef.app.feature.order.data.OrderNotices
import mg.beef.app.feature.profile.domain.NotificationTopic
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.update.data.UpdatedReceiver
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

internal val photos = Notice(
    "n1", NotificationType.PHOTOS_ADDED, "m1", "u2", 1_000, false, 0, "Coco Pizza", NotificationTarget.Meal("m1")
)
internal val toRate = photos.copy(id = "n2", type = NotificationType.MEAL_TO_RATE, occurredAt = 2_000)
private val outing = photos.copy(
    id = "n3",
    type = NotificationType.OUTING_PROPOSED,
    subjectId = "s1",
    target = NotificationTarget.Outing("s1")
)

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class PushNoticesTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val manager = checkNotNull(context.getSystemService<NotificationManager>())
    private val repository = MemoryNotifications()
    private val muted = MutableStateFlow<Set<NotificationTopic>?>(null)
    private val session = MutableStateFlow<Session>(inCrew())
    private val visiblePage = MutableStateFlow<VisiblePage?>(null)
    private val isSilent = MutableStateFlow(false)
    private val notices = PushNotices(context, repository, muted, session, visiblePage, isSilent)
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    @Before
    fun start() {
        shadowOf(context).grantPermissions(POST_NOTIFICATIONS)
        repository.notifications.value = listOf(toRate, photos, outing)
        context.createNoticeChannels()
        scope.launch { notices.follow() }
    }

    @After
    fun stop() = scope.cancel()

    private fun show(vararg ids: String) = ids.map { id -> runBlocking { notices.show(id) } }

    private fun shown(): List<StatusBarNotification> = manager.activeNotifications.toList()

    private fun Notification.title() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    private fun Notification.text() = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()

    @Test
    fun `elle dit qui et où, et l'écran verrouillé peut le cacher`() {
        assertEquals(listOf(true), show("n1"))

        val notice = shown().single().notification
        assertEquals("Ben a ajouté des photos", notice.title())
        assertTrue(notice.text(), "Coco Pizza" in notice.text().orEmpty())
        assertEquals("photos", notice.channelId)
        assertEquals("Nouvelles photos", manager.getNotificationChannel("photos").name)
        assertEquals(Notification.VISIBILITY_PRIVATE, notice.visibility)
        assertEquals("Du nouveau dans ton groupe", notice.publicVersion.title())
        assertNull(notice.publicVersion.text())
    }

    @Test
    fun `plusieurs nouvelles du même repas n'en font qu'une, et l'appui les ouvre toutes`() {
        show("n1", "n2", "n3")

        assertEquals(2, shown().size)
        val meal = shown().single { it.notification.channelId == "meals_to_rate" }.notification
        assertEquals("Un repas attend tes notes", meal.title())
        assertEquals("2 nouvelles", meal.extras.getCharSequence(Notification.EXTRA_SUB_TEXT).toString())
        val lines = meal.extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES).orEmpty().map { it.toString() }
        assertEquals(listOf("Un repas attend tes notes", "Ben a ajouté des photos"), lines)
        val intent: Intent = shadowOf(meal.contentIntent).savedIntent
        assertEquals(listOf("n2", "n1"), intent.readNoticeIds())
    }

    @Test
    fun `le ménage au démarrage laisse la notification de mise à jour`() {
        UpdatedReceiver().onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        scope.launch { PushNotices(context, repository, muted, session, visiblePage, isSilent).follow() }
        runBlocking { OrderNotices(context, MemoryOrders(), PhoneAlerts(context, hasPush = false)) { 0 }.refresh() }

        assertEquals("updates", shown().single().notification.channelId)
    }

    @Test
    fun `silencieuse, elle s'affiche sans sonner`() {
        show("n1")
        isSilent.value = true
        show("n3")

        val behaviors = shown().associate { it.notification.channelId to it.notification.groupAlertBehavior }
        assertEquals(Notification.GROUP_ALERT_ALL, behaviors["photos"])
        // Seule d'un groupe sans résumé : Android l'affiche sans son ni vibration.
        assertEquals(Notification.GROUP_ALERT_SUMMARY, behaviors["outings"])
    }

    @Test
    fun `balayée, elle ne revient pas avec la suivante`() {
        show("n1")
        manager.cancelAll()
        show("n2")

        val intent = shadowOf(shown().single().notification.contentIntent).savedIntent
        assertEquals(listOf("n2"), intent.readNoticeIds())
    }

    @Test
    fun `la page déjà sous les yeux ne prévient pas, une autre si`() {
        visiblePage.value = VisiblePage(NotificationTarget.Meal("m1"))
        assertEquals(listOf(true, true), show("n1", "n3"))
        assertEquals("outings", shown().single().notification.channelId)

        manager.cancelAll()
        visiblePage.value = VisiblePage(target = null, isList = true)
        show("n1", "n3")
        assertTrue(shown().isEmpty())
    }

    @Test
    fun `déjà lue ou coupée ici, elle ne s'affiche pas`() {
        repository.notifications.value = listOf(photos.copy(isRead = true), outing)
        muted.value = setOf(NotificationTopic.OUTINGS)

        assertEquals(listOf(true, true), show("n1", "n3"))
        assertTrue(shown().isEmpty())
    }

    @Test
    fun `pas encore reçue, elle le dit pour qu'on réessaie`() {
        assertEquals(listOf(false), show("inconnue"))
    }

    @Test
    fun `lue dans l'app, elle quitte le téléphone`() {
        show("n1", "n3")
        repository.notifications.value = listOf(toRate, photos.copy(isRead = true), outing)

        assertEquals("outings", shown().single().notification.channelId)
    }

    @Test
    fun `à la déconnexion, tout disparaît et rien ne revient, sauf ce qui n'est pas à elles`() {
        show("n1", "n3")
        manager.notify("o1", 1, Notification.Builder(context, "orders").setSmallIcon(1).build())

        session.value = Session.SignedOut()
        assertEquals(listOf(true), show("n1"))

        assertEquals(listOf("o1"), shown().map { it.tag })
    }

    @Test
    fun `sans autorisation, rien ne s'affiche`() {
        shadowOf(manager).setNotificationsEnabled(false)
        assertEquals(listOf(true), show("n1"))
        assertFalse(shown().any())
    }
}

internal class MemoryNotifications : NotificationRepository {
    override val notifications = MutableStateFlow<List<Notice>>(emptyList())

    override suspend fun markRead(id: String) =
        notifications.update { all -> all.map { if (it.id == id) it.copy(isRead = true) else it } }

    override suspend fun markAllRead() = Unit

    override suspend fun forgetOld() = Unit
}

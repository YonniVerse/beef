package mg.beef.app.feature.profile

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.dishJson
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.placeJson
import mg.beef.app.core.data.profileJson
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.profile.data.RoomProfileRepository
import mg.beef.app.feature.profile.domain.CrewFigures
import mg.beef.app.feature.profile.domain.FavoriteDish
import mg.beef.app.feature.profile.domain.NotificationTopic
import mg.beef.app.feature.profile.domain.PersonFigures
import mg.beef.app.feature.profile.domain.PersonName
import mg.beef.app.feature.session.data.AccountStore
import mg.beef.app.feature.session.domain.Session
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class ProfileSendingTest {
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
        val lists = mapOf(
            "places" to listOf(placeJson("p1")),
            "menuItems" to listOf(dishJson("d1")),
            "meals" to listOf(mealJson("m1", photoIds = listOf("f1")), mealJson("m2"))
        )
        phone.answer(200, PageJson("k", lists = lists).toString())
        assertEquals(SyncOutcome.DONE, sync())
        phone.receivedRequests()
    }

    private fun sync() = runBlocking { synchronizer.run() }

    private fun refresh(vararg mutedTopics: String) {
        phone.answer(200, profileJson(mutedTopics = mutedTopics.toList()))
        runBlocking { repository.refresh() }
        phone.receivedRequests()
    }

    private fun muted() = runBlocking { repository.mutedTopics.first() }

    private fun myName(): String? {
        val session = runBlocking { AccountStore(phone.database, phone.photos).observe(flowOf("jeton")).first() }
        return (session as Session.InCrew).crew.self?.name
    }

    private fun rename(name: String) = runBlocking { repository.rename(USER_ID, checkNotNull(PersonName.parse(name))) }

    @Test
    fun `les chiffres se comptent sans réseau`() {
        assertEquals(PersonFigures(2, 1, 0), runBlocking { repository.figuresOf(USER_ID).first() })
        assertEquals(PersonFigures(2, 1, 1), runBlocking { repository.figuresOf("u2").first() })
        assertEquals(CrewFigures(2, 1, 1, 1), runBlocking { repository.crewFigures.first() })
    }

    @Test
    fun `le plat préféré vient de mes notes, avec une photo de ce repas`() {
        val mine = runBlocking { repository.favoriteDishOf(USER_ID).first() }

        assertEquals(4 to "https://x/f1", mine?.taste to photoOfMeal("m1"))
        assertNull("Une note cachée ne compte pas", runBlocking { repository.favoriteDishOf("u2").first() })
    }

    private fun photoOfMeal(id: String) = runBlocking {
        phone.database.profiles.observeFavoriteDish(USER_ID, FavoriteDish.MINIMUM_TASTE).first()
    }?.takeIf { it.mealId == id }?.photo

    @Test
    fun `les réglages manquent tant qu'ils ne sont pas reçus, puis restent hors ligne`() {
        assertNull(muted())
        refresh("photos", "outing_reminder", "futur")
        assertEquals(setOf(NotificationTopic.PHOTOS), muted())

        phone.answer(503)
        runBlocking { repository.refresh() }
        assertEquals(setOf(NotificationTopic.PHOTOS), muted())
    }

    @Test
    fun `un type coupé hors ligne résiste à une relecture, et seul le dernier choix part`() {
        refresh()
        runBlocking {
            repository.switchTopic(NotificationTopic.GOALS, isEnabled = true)
            repository.switchTopic(NotificationTopic.GOALS, isEnabled = false)
        }
        refresh()
        assertEquals(setOf(NotificationTopic.GOALS), muted())

        phone.answer(200, PageJson("k").toString())
        phone.answer(200, profileJson(mutedTopics = listOf("goals")))
        assertEquals(SyncOutcome.DONE, sync())
        assertEquals(listOf("GET /sync", "PUT /profile/notifications"), phone.receivedRequests())
        assertEquals(setOf(NotificationTopic.GOALS), muted())
    }

    @Test
    fun `un réglage refusé reprend sa valeur et le dit`() {
        refresh()
        runBlocking { repository.switchTopic(NotificationTopic.GOALS, isEnabled = false) }
        phone.answer(200, PageJson("k").toString())
        phone.answer(422, """{"message":"","errors":{}}""")
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(emptySet<NotificationTopic>(), muted())
        val refusal = runBlocking { phone.database.syncState().observeFirstRefusal().first() }
        assertEquals(EntryKind.SWITCH_TOPIC, refusal?.kind)
    }

    @Test
    fun `mon nouveau nom se voit tout de suite, survit à une réception, puis reste`() {
        rename("  Ana   Bis ")
        phone.answer(200, PageJson("k").toString())
        phone.answer(503)
        assertEquals(SyncOutcome.RETRY_LATER, sync())
        assertEquals("Ana Bis", myName())

        phone.answer(200, PageJson("k").toString())
        phone.answer(200, profileJson("Ana Bis"))
        assertEquals(SyncOutcome.DONE, sync())
        assertEquals("Ana Bis", myName())
    }

    @Test
    fun `un nom refusé rend l'ancien`() {
        rename("Zut")
        phone.answer(200, PageJson("k").toString())
        phone.answer(422, """{"message":"","errors":{}}""")
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals("Ana", myName())
    }

    @Test
    fun `un nom vide ou trop long ne part pas`() {
        assertNull(PersonName.parse("   "))
        assertNull(PersonName.parse("a".repeat(41)))
    }
}

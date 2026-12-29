package mg.beef.app.core.sync

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.database.queue
import mg.beef.app.core.data.dishJson
import mg.beef.app.core.data.goalJson
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.orderJson
import mg.beef.app.core.data.outingJson
import mg.beef.app.core.data.placeJson
import mg.beef.app.core.data.profileJson
import mg.beef.app.core.domain.EntryKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val PHOTO_RECEIPT = """{"receipt":{"public_id":"x","version":1,"format":"jpg","signature":"s"}}"""
private const val NEW_OUTING = """{"id":"s1","plannedAt":"2027-01-05T19:00:00+03:00","placeId":"p1"}"""
private const val NEW_MEAL = """{"id":"s1","placeId":"p1","eatenAt":"2026-12-12T19:30:00+03:00","mode":"takeaway",
    "proofType":"photo","participants":[]}"""
private const val PHOTO = """{"id":"s1","authorId":"u1","thumbnailUrl":"https://x/s1","url":"https://x/o"}"""

/** Un type ajouté sans adresse, sans rangement ou sans refus prévu fait échouer ces tests, qui les parcourent tous. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class EveryEntryTest {
    @get:Rule
    val phone = ServerRule()
    private val profile = profileJson().removeSurrounding("{\"data\":", "}")
    private val store by lazy { SyncStore(phone.database) }

    /** La demande attendue pour chaque type, et la réponse du serveur. Vide : une réponse sans contenu. */
    private val exchanges = mapOf(
        EntryKind.ADD_PLACE to ("POST /places" to placeJson("s1")),
        EntryKind.CORRECT_PLACE to ("PATCH /places/s1" to placeJson("s1")),
        EntryKind.ADD_FAVORITE to ("PUT /places/s1/favorite" to ""),
        EntryKind.REMOVE_FAVORITE to ("DELETE /places/s1/favorite" to ""),
        EntryKind.ADD_DISH to ("POST /places/x1/menu-items" to "[${dishJson("s1")}]"),
        EntryKind.CORRECT_DISH to ("PATCH /menu-items/s1" to dishJson("s1")),
        EntryKind.RECORD_MEAL to ("POST /meals" to mealJson("s1")),
        EntryKind.JOIN_MEAL to ("PUT /meals/x1/participation" to mealJson("x1")),
        EntryKind.LEAVE_MEAL to ("DELETE /meals/x1/participation" to mealJson("x1")),
        EntryKind.FILL_SHARE to ("PUT /meals/x1/dishes" to mealJson("x1")),
        EntryKind.CORRECT_MEAL to ("PATCH /meals/x1" to mealJson("x1")),
        EntryKind.RATE_MEAL to ("PUT /meals/x1/rating" to mealJson("x1")),
        EntryKind.DELETE_MEAL to ("DELETE /meals/x1" to ""),
        EntryKind.ADD_PHOTO to ("POST /meals/x1/photos" to PHOTO),
        EntryKind.DELETE_PHOTO to ("DELETE /photos/s1" to ""),
        EntryKind.START_ORDER to ("POST /orders" to orderJson("s1")),
        EntryKind.STOP_ORDER to ("PUT /orders/s1/stop" to orderJson("s1")),
        EntryKind.CORRECT_ORDER to ("PATCH /orders/s1" to orderJson("s1")),
        EntryKind.ABANDON_ORDER to ("DELETE /orders/s1" to ""),
        EntryKind.ADD_OUTING to ("POST /outings" to outingJson("s1")),
        EntryKind.CHANGE_OUTING to ("PATCH /outings/x1" to outingJson("x1")),
        EntryKind.ANSWER_OUTING to ("PUT /outings/x1/answer" to outingJson("x1")),
        EntryKind.LINK_OUTING_MEAL to ("PUT /outings/x1/meal" to outingJson("x1")),
        EntryKind.DELETE_OUTING to ("DELETE /outings/x1" to ""),
        EntryKind.ADD_GOAL to ("POST /goals" to goalJson("s1")),
        EntryKind.CHANGE_GOAL to ("PATCH /goals/s1" to goalJson("s1")),
        EntryKind.REMOVE_GOAL to ("DELETE /goals/s1" to ""),
        EntryKind.READ_NOTIFICATION to ("PUT /notifications/s1/read" to ""),
        EntryKind.READ_NOTIFICATIONS to ("PUT /notifications/read" to ""),
        EntryKind.RENAME_SELF to ("PATCH /profile" to profile),
        EntryKind.SET_SELF_PHOTO to ("PUT /profile/photo" to profile),
        EntryKind.REMOVE_SELF_PHOTO to ("DELETE /profile/photo" to profile),
        EntryKind.SWITCH_TOPIC to ("PUT /profile/notifications" to profile),
        EntryKind.SET_TASTES to ("PUT /profile/tastes" to "")
    )

    @Before
    fun signIn() = runBlocking {
        phone.database.syncState().save(SyncStateEntity(USER_ID))
        phone.tokens.save("jeton")
    }

    private suspend fun enqueue(kind: EntryKind): OutboxEntity {
        val body = when (kind) {
            EntryKind.ADD_PHOTO, EntryKind.SET_SELF_PHOTO -> PHOTO_RECEIPT
            EntryKind.ADD_OUTING -> NEW_OUTING
            EntryKind.RECORD_MEAL -> NEW_MEAL
            EntryKind.SET_TASTES -> """{"answers":[]}"""
            else -> "{}"
        }
        phone.database.queue(kind, "s1", body, parentId = "x1")
        return checkNotNull(store.nextEntry())
    }

    private suspend fun refusal() = phone.database.syncState().observeFirstRefusal().first()

    @Test
    fun `chaque type part à son adresse et sa réponse se range`() = runBlocking {
        assertEquals(EntryKind.entries.toSet(), exchanges.keys)
        exchanges.forEach { (kind, exchange) ->
            val (line, answer) = exchange
            val entry = enqueue(kind)
            if (answer.isEmpty()) phone.answer(204) else phone.answer(200, """{"data":$answer}""")

            val result = phone.sender(store).send(entry)

            assertEquals(kind.name, listOf(line), phone.receivedRequests())
            assertTrue("$kind : $result", result is ApiResult.Success)
            if (result is ApiResult.Success) store.onSent(entry, result.value)
            assertEquals(kind.name, 0, phone.database.outbox().count())
        }
    }

    @Test
    fun `chaque type refusé quitte la file et prévient une fois`() = runBlocking {
        EntryKind.entries.forEach { kind ->
            store.onRefused(enqueue(kind), ApiResult.Refused("inconnu"))

            assertEquals(kind.name, 0, phone.database.outbox().count())
            assertEquals(kind, refusal()?.kind)
            refusal()?.let { phone.database.syncState().removeRefusal(it.id) }
            assertEquals(kind.name, null, refusal())
        }
    }

    @Test
    fun `un choix remplacé pendant son envoi ne dérange pas s'il est refusé`() = runBlocking {
        val kinds = listOf(
            EntryKind.RENAME_SELF,
            EntryKind.SET_SELF_PHOTO,
            EntryKind.SWITCH_TOPIC,
            EntryKind.SET_TASTES,
            EntryKind.CHANGE_GOAL
        )
        kinds.forEach { kind ->
            val sent = enqueue(kind)
            phone.database.outbox().remove(sent.position)
            enqueue(kind)

            store.onRefused(sent, ApiResult.Refused("inconnu"))

            assertEquals(kind.name, null, refusal())
            assertEquals("Le nouveau choix part", 1, phone.database.outbox().count())
            phone.database.pending.clear()
        }
    }
}

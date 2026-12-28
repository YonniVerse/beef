package mg.beef.app.feature.goal

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.api.toEpochMillis
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.goalJson
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.goal.data.RoomGoalRepository
import mg.beef.app.feature.goal.domain.GoalPeriod
import mg.beef.app.feature.goal.domain.GoalPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val Monthly = GoalPlan.Outings(target = 4, GoalPeriod.MONTH, isWholeCrewRequired = false)

/** Objectifs choisis, changés et retirés sans réseau. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class GoalSendingTest {
    @get:Rule
    val phone = ServerRule()
    private var now = "2026-12-20T10:00:00+03:00".toEpochMillis()
    private val repository by lazy { RoomGoalRepository(phone.database, phone.scheduler) { now } }
    private val synchronizer by lazy { phone.synchronizer { 0 } }

    @Before
    fun receiveGoal() {
        runBlocking {
            phone.database.syncState().save(SyncStateEntity(USER_ID))
            phone.tokens.save("jeton")
        }
        answerPage(goalJson("00g1"))
        assertEquals(SyncOutcome.DONE, sync())
        phone.receivedRequests()
    }

    private fun answerPage(vararg goals: String) =
        phone.answer(200, PageJson("k", lists = mapOf("goals" to goals.toList())).toString())

    private fun sync() = runBlocking { synchronizer.run() }

    private fun goals() = runBlocking { repository.goals.first() }

    private fun refusalCode() = runBlocking { phone.database.syncState().observeFirstRefusal().first() }?.code

    @Test
    fun `l'avancée reçue repart de zéro une fois la période finie`() {
        assertEquals(Monthly, goals().single().plan)
        assertEquals(1, goals().single().progress?.count)

        now = "2027-01-02T10:00:00+03:00".toEpochMillis()

        assertEquals(0 to 4, goals().single().progress?.run { count to total })
    }

    @Test
    fun `un objectif choisi hors ligne se voit sans compte inventé, puis prend celui du serveur`() {
        runBlocking { repository.add(GoalPlan.Card("p1")) }
        val added = goals().last()
        assertEquals(GoalPlan.Card("p1") to null, added.plan to added.progress)

        answerPage(goalJson("00g1"))
        phone.answer(503)
        assertEquals(SyncOutcome.RETRY_LATER, sync())
        assertEquals("La liste complète du serveur ne l'efface pas", 2, goals().size)
        repeat(2) { phone.server.takeRequest() }

        answerPage(goalJson("00g1"))
        phone.answer(
            201,
            """{"data":{"id":"${added.id}","type":"place_card","period":null,"isWholeCrewRequired":false,
            "placeId":"p1","count":3,"total":8,"isAchieved":false,"periodEndsAt":null}}"""
        )
        assertEquals(SyncOutcome.DONE, sync())

        phone.server.takeRequest()
        val sent = phone.server.takeRequest().body?.utf8()
        assertEquals("""{"id":"${added.id}","type":"place_card","placeId":"p1"}""", sent)
        assertEquals(3 to 8, goals().last().progress?.run { count to total })
    }

    @Test
    fun `changer le nombre garde le compte, changer la règle attend le serveur`() {
        runBlocking { repository.change(goals().single(), Monthly.copy(target = 1)) }
        assertEquals(true, goals().single().progress?.isAchieved)

        runBlocking { repository.change(goals().single(), Monthly.copy(isWholeCrewRequired = true)) }
        assertNull(goals().single().progress)

        answerPage(goalJson("00g1"))
        phone.answer(200, """{"data":${goalJson("00g1", count = 0)}}""")
        assertEquals(SyncOutcome.DONE, sync())
        assertEquals("Seul le dernier choix part", listOf("GET /sync", "PATCH /goals/00g1"), phone.receivedRequests())
    }

    @Test
    fun `un changement refusé rend l'objectif d'avant`() {
        runBlocking { repository.change(goals().single(), Monthly.copy(target = 9)) }
        answerPage(goalJson("00g1"))
        phone.answer(422, """{"code":"invalid_goal","message":""}""")
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals(Monthly to "invalid_goal", goals().single().plan to refusalCode())
    }

    @Test
    fun `un vingt et unième objectif refusé disparaît avec ses changements`() {
        runBlocking {
            repository.add(GoalPlan.Card("p1"))
            repository.change(goals().last(), GoalPlan.Card("p2"))
        }
        answerPage(goalJson("00g1"))
        phone.answer(409, """{"code":"goal_limit_reached","message":""}""")
        assertEquals(SyncOutcome.DONE, sync())

        assertEquals("goal_limit_reached", refusalCode())
        assertEquals(listOf("00g1"), goals().map { it.id })
        assertEquals(0, runBlocking { phone.database.outbox().count() })
    }

    @Test
    fun `un objectif retiré ici ne revient pas, même si quelqu'un l'avait déjà retiré`() {
        runBlocking { repository.remove("00g1") }
        assertTrue(goals().isEmpty())

        answerPage(goalJson("00g1"))
        phone.answer(404, """{"code":"goal_not_found","message":""}""")
        assertEquals(SyncOutcome.DONE, sync())

        assertTrue(goals().isEmpty())
        assertNull(refusalCode())
    }
}

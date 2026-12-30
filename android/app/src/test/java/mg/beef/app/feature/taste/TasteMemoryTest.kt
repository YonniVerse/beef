package mg.beef.app.feature.taste

import android.app.Application
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.database.MealDishEaterEntity
import mg.beef.app.core.data.database.MealEntity
import mg.beef.app.core.data.database.MealRows
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.database.queue
import mg.beef.app.core.data.dishJson
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.feature.taste.data.RoomTasteRepository
import mg.beef.app.feature.taste.domain.SkippedPlace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val Diego = ZoneId.of("Indian/Antananarivo")

/** Ce que le téléphone sait des repas et des lieux passés, tel que le moteur le reçoit. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class TasteMemoryTest {
    @get:Rule
    val phone = ServerRule()
    private var now = at("2026-12-30T20:00")
    private val tastes by lazy { RoomTasteRepository(phone.database, phone.scheduler, { now }, { Diego }) }

    @Before
    fun receiveMenu() = runBlocking {
        phone.database.syncState().save(SyncStateEntity(USER_ID))
        phone.tokens.save("jeton")
        val dishes = listOf(dishJson("d1"), dishJson("d2", isRetired = true))
        phone.answer(200, PageJson("k", lists = mapOf("menuItems" to dishes)).toString())
        assertEquals(SyncOutcome.DONE, phone.synchronizer { 0 }.run())
    }

    private fun at(moment: String) = LocalDateTime.parse(moment).atZone(Diego).toInstant().toEpochMilli()

    private fun memory() = runBlocking { tastes.memory.first() }

    private fun skipTonight(placeId: String = "p1") = runBlocking { tastes.skipTonight(placeId) }

    /** Ana met 4 et Ben met 2, même si le serveur n'aurait pas dû donner la note de Ben. */
    private fun saveMeal(id: String, dishId: String, isRevealed: Boolean) = runBlocking {
        val meal = MealEntity(id, USER_ID, "p1", 5, "on_site", "photo", null, null, null, null, isRevealed, 9)
        val eaters = listOf(USER_ID to 4, "u2" to 2).map { (person, taste) ->
            MealDishEaterEntity(id, dishId, person, sizeLabel = null, price = null, taste = taste)
        }
        phone.database.meals().replace(MealRows(meal, emptyList(), eaters, emptyList(), emptyList()))
    }

    private fun tastesByPerson() = memory().eaten.associate { it.personId to it.taste }

    @Test
    fun `une note secrète n'est donnée que si c'est la mienne`() {
        saveMeal("m1", "d1", isRevealed = false)

        assertEquals(mapOf(USER_ID to 4, "u2" to null), tastesByPerson())
        assertTrue(memory().eaten.none { it.isRevealed })
        assertTrue("La moyenne du plat trahirait la note", memory().eaten.all { it.dish.rating == null })
    }

    @Test
    fun `un repas révélé donne toutes ses notes, plats retirés compris`() {
        saveMeal("m1", "d2", isRevealed = true)

        assertEquals(mapOf(USER_ID to 4, "u2" to 2), tastesByPerson())
        val mine = memory().eaten.first { it.personId == USER_ID }
        assertEquals(listOf("d2", "p1", 5L, true), listOf(mine.dish.id, mine.placeId, mine.eatenAt, mine.isRevealed))
        assertTrue(mine.dish.isRetired)
        assertNull(mine.dish.rating)
    }

    @Test
    fun `ma note qui attend son envoi compte déjà`() {
        saveMeal("m1", "d1", isRevealed = false)
        val body = """{"tastes":[{"menuItemId":"d1","score":1}]}"""
        runBlocking { phone.database.queue(EntryKind.RATE_MEAL, "m1", body, parentId = "m1") }

        assertEquals(mapOf(USER_ID to 1, "u2" to null), tastesByPerson())
    }

    @Test
    fun `un repas que l'on vient de supprimer ne compte plus`() {
        saveMeal("m1", "d1", isRevealed = true)
        runBlocking { phone.database.queue(EntryKind.DELETE_MEAL, "m1", body = "", parentId = "m1") }

        assertTrue(memory().eaten.isEmpty())
    }

    @Test
    fun `un lieu passé le soir revient à cinq heures le lendemain`() {
        skipTonight()

        assertEquals(listOf(SkippedPlace("p1", now, at("2026-12-31T05:00"))), memory().skips)
    }

    @Test
    fun `à une heure du matin, c'est encore ce soir, et à cinq heures le jour suivant`() {
        now = at("2026-12-31T01:00")
        skipTonight()
        assertEquals(at("2026-12-31T05:00"), memory().skips.single().hiddenUntil)

        now = at("2026-12-31T05:00")
        skipTonight("p2")
        assertEquals(at("2027-01-01T05:00"), memory().skips.single { it.placeId == "p2" }.hiddenUntil)
    }

    @Test
    fun `annuler rend le lieu ce soir sans oublier les soirs d'avant`() {
        skipTonight()
        val yesterday = memory().skips
        now = at("2026-12-31T20:00")
        skipTonight()
        now += 1
        skipTonight()
        assertEquals("Deux appuis le même soir ne comptent qu'une fois", 2, memory().skips.size)

        runBlocking { tastes.undoSkip("p1") }

        assertEquals(yesterday, memory().skips)
    }

    @Test
    fun `un lieu passé s'oublie après trente jours`() {
        skipTonight("p1")
        now += 30 * DAY
        skipTonight("p2")
        assertEquals(setOf("p1", "p2"), memory().skips.map { it.placeId }.toSet())

        now += 1
        skipTonight("p3")
        assertEquals(setOf("p2", "p3"), memory().skips.map { it.placeId }.toSet())
    }
}

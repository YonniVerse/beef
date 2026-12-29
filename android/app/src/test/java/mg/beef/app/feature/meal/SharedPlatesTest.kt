package mg.beef.app.feature.meal

import java.time.LocalDateTime
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.domain.MealPerson
import mg.beef.app.feature.meal.domain.fillPlates
import mg.beef.app.feature.meal.domain.plates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mêmes règles que le serveur, pour que le téléphone montre tout de suite ce qu'il répondra. */
class SharedPlatesTest {
    private val reine = MealDish("reine", "Reine", price = 32000)
    private val nobodyAte = listOf("ana", "ben", "chloé").map { MealPerson(it, it) }

    private fun reineWith(vararg ids: String) = listOf(reine.copy(sharedWith = ids.toList()))

    private fun List<MealPerson>.companions(id: String): List<String>? =
        single { it.id == id }.dishes.find { it.id == "reine" }?.sharedWith?.sorted()

    @Test
    fun `partager remplit la part de qui n'a rien confirmé`() {
        val people = nobodyAte.fillPlates("ana", reineWith("ben"), senderId = "ana")

        assertEquals(listOf("ben"), people.companions("ana"))
        assertEquals(listOf("ana"), people.companions("ben"))
        assertEquals("ana", people.single { it.id == "ben" }.filledById)
        assertTrue(people.single { it.id == "chloé" }.dishes.isEmpty())
    }

    @Test
    fun `une part confirmée ne reçoit pas un plat de plus`() {
        val confirmed = nobodyAte.fillPlates("ben", listOf(MealDish("royale", "Royale")), senderId = "ben")

        val people = confirmed.fillPlates("ana", reineWith("ben"), senderId = "ana")

        assertEquals(listOf("royale"), people.single { it.id == "ben" }.dishes.map { it.id })
        assertEquals(emptyList<String>(), people.companions("ana"))
    }

    @Test
    fun `une part confirmée avec le même plat se relie`() {
        val confirmed = nobodyAte.fillPlates("ben", listOf(reine), senderId = "ben")

        val people = confirmed.fillPlates("ana", reineWith("ben"), senderId = "ana")

        assertEquals(listOf("ana"), people.companions("ben"))
        assertEquals("ben", people.single { it.id == "ben" }.filledById)
    }

    @Test
    fun `rejoindre une assiette partagée, c'est la partager avec tous`() {
        val shared = nobodyAte.fillPlates("ana", reineWith("ben"), senderId = "ana")

        val people = shared.fillPlates("chloé", reineWith("ana"), senderId = "chloé")

        assertEquals(listOf("ana", "ben"), people.companions("chloé"))
        assertEquals(listOf("ben", "chloé"), people.companions("ana"))
        assertEquals(listOf("ana", "chloé"), people.companions("ben"))
    }

    @Test
    fun `ne plus partager reprend le plat donné, pas celui qui est confirmé`() {
        val shared = nobodyAte.fillPlates("ana", reineWith("ben"), senderId = "ana")

        val taken = shared.fillPlates("ana", reineWith(), senderId = "ana")
        val confirmed = shared.fillPlates("ben", reineWith("ana"), senderId = "ben")
            .fillPlates("ana", reineWith(), senderId = "ana")

        assertEquals(null, taken.companions("ben"))
        assertEquals(emptyList<String>(), confirmed.companions("ben"))
    }

    @Test
    fun `qui retire son plat le laisse aux autres`() {
        val shared = nobodyAte.fillPlates("ana", reineWith("ben"), senderId = "ana")

        val people = shared.fillPlates("ben", listOf(MealDish("royale", "Royale")), senderId = "ben")

        assertEquals(emptyList<String>(), people.companions("ana"))
    }

    @Test
    fun `sur la table, un plat partagé compte une fois et deux plats pareils comptent deux fois`() {
        val meal = Meal(
            "m1",
            "ben",
            "p1",
            "Su e Giù",
            LocalDateTime.of(2026, 12, 12, 19, 30),
            MealMode.ON_SITE,
            "ana",
            nobodyAte.fillPlates("ben", reineWith("ana"), senderId = "ben")
                .fillPlates("chloé", listOf(reine), senderId = "chloé")
        )

        assertEquals(
            listOf(listOf("ana", "ben"), listOf("chloé")),
            meal.plates().map { plate ->
                plate.eaters.map { it.id }
            }
        )
    }
}

package mg.beef.app.feature.meal

import java.time.LocalDateTime
import mg.beef.app.feature.meal.domain.Criterion
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.domain.MealPerson
import mg.beef.app.feature.meal.domain.MealRating
import mg.beef.app.feature.meal.domain.MealStage
import mg.beef.app.feature.meal.domain.RatingDraft
import mg.beef.app.feature.meal.domain.toReveal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealTest {
    private val people = listOf("ana", "ben", "chloé").map { MealPerson(it, it, hasRated = true) }
    private val meal = Meal(
        id = "m1",
        placeId = "p1",
        placeName = "Su e Giù",
        eatenAt = LocalDateTime.of(2026, 12, 12, 19, 30),
        mode = MealMode.ON_SITE,
        selfId = "ana",
        people = people,
        dishes = listOf(
            MealDish("reine", "Reine", null, null, listOf("ana", "ben")),
            MealDish("royale", "Royale", null, null, listOf("ana", "chloé"))
        )
    )

    private fun ratingOf(userId: String, vararg tastes: Int) =
        MealRating(userId, tastes.withIndex().associate { "plat ${it.index}" to it.value }, emptyMap())

    @Test
    fun `sans ma note, rien ne se montre, même après la révélation`() {
        assertEquals(MealStage.TO_RATE, meal.stage)
        assertEquals(MealStage.TO_RATE, meal.copy(isRevealed = true).stage)
    }

    @Test
    fun `ma note pas encore envoyée fait attendre, même si tous les autres ont noté`() {
        val pending = meal.copy(pendingRating = ratingOf("ana", 4))
        assertEquals(MealStage.WAITING, pending.stage)
        assertEquals(MealStage.WAITING, pending.copy(isRevealed = true).stage)
        assertTrue(pending.canCorrectRating)
    }

    @Test
    fun `la révélation ferme la correction`() {
        val revealed = meal.copy(ratings = listOf(ratingOf("ana", 4)), isRevealed = true)
        assertEquals(MealStage.REVEALED, revealed.stage)
        assertFalse(revealed.canCorrectRating)
    }

    @Test
    fun `une note demande chacun de mes plats et chaque critère du mode`() {
        val scores = listOf(Criterion.QUANTITY, Criterion.PRICE, Criterion.AMBIANCE, Criterion.WELCOME).associateWith {
            3
        }
        val draft = RatingDraft(mapOf("reine" to 5, "royale" to 4), scores, " Bien ")
        assertTrue(draft.isComplete(meal))
        assertFalse(draft.copy(tastes = mapOf("reine" to 5)).isComplete(meal))
        assertFalse(draft.isComplete(meal.copy(mode = MealMode.DELIVERY)))

        val extra = draft.copy(tastes = draft.tastes + ("autre" to 1), scores = scores + (Criterion.SERVICE to 2))
        assertEquals(MealRating("ana", draft.tastes, scores, "Bien"), extra.toRating(meal))
    }

    @Test
    fun `la révélation finit par ma carte et donne la moyenne des personnes`() {
        val ratings = listOf(ratingOf("ana", 4, 3), ratingOf("ben", 5), ratingOf("chloé", 3))

        val reveal = meal.copy(ratings = ratings).toReveal()

        assertEquals(listOf("ben" to 5.0, "chloé" to 3.0, "ana" to 3.5), reveal.cards.map { it.userId to it.score })
        assertEquals(11.5 / 3, reveal.average ?: 0.0, 0.001)
        assertEquals("ben", reveal.favorite?.userId)
    }

    @Test
    fun `sans note d'une personne ou à égalité, la révélation n'invente rien`() {
        val tie = meal.copy(ratings = listOf(ratingOf("ana", 4), ratingOf("ben", 4))).toReveal()
        assertNull(tie.cards.single { it.userId == "chloé" }.score)
        assertEquals(4.0, tie.average ?: 0.0, 0.0)
        assertNull(tie.favorite)
        assertNull(meal.copy(ratings = listOf(ratingOf("ana", 4))).toReveal().favorite)
    }
}

package mg.beef.app.feature.meal

import java.time.LocalDateTime
import mg.beef.app.feature.meal.domain.Criterion
import mg.beef.app.feature.meal.domain.Landing
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.domain.MealPerson
import mg.beef.app.feature.meal.domain.MealRating
import mg.beef.app.feature.meal.domain.MealStage
import mg.beef.app.feature.meal.domain.Mood
import mg.beef.app.feature.meal.domain.RatingDraft
import mg.beef.app.feature.meal.domain.Verdict
import mg.beef.app.feature.meal.domain.canCorrectRating
import mg.beef.app.feature.meal.domain.landings
import mg.beef.app.feature.meal.domain.toReveal
import mg.beef.app.feature.meal.domain.verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealTest {
    private val reine = MealDish("reine", "Reine")
    private val royale = MealDish("royale", "Royale")
    private val people = listOf(
        MealPerson("ana", "ana", hasRated = true, filledById = "ana", dishes = listOf(reine, royale)),
        MealPerson("ben", "ben", hasRated = true, filledById = "ben", dishes = listOf(reine)),
        MealPerson("chloé", "chloé", hasRated = true, filledById = "chloé", dishes = listOf(royale))
    )
    private val meal = Meal(
        id = "m1",
        authorId = "ana",
        placeId = "p1",
        placeName = "Su e Giù",
        eatenAt = LocalDateTime.of(2026, 12, 12, 19, 30),
        mode = MealMode.ON_SITE,
        selfId = "ana",
        people = people
    )
    private val myRating = MealRating("ana", mapOf("reine" to 4, "royale" to 3), emptyMap())

    private fun ratingOf(userId: String, vararg tastes: Int) =
        MealRating(userId, tastes.withIndex().associate { "plat ${it.index}" to it.value }, emptyMap())

    @Test
    fun `sans ma note, rien ne se montre, même après la révélation`() {
        assertEquals(MealStage.TO_RATE, meal.stage)
        assertEquals(MealStage.TO_RATE, meal.copy(isRevealed = true).stage)
    }

    @Test
    fun `ma note pas encore envoyée fait attendre, même si tous les autres ont noté`() {
        val pending = meal.copy(pendingRating = myRating)
        assertEquals(MealStage.WAITING, pending.stage)
        assertEquals(MealStage.WAITING, pending.copy(isRevealed = true).stage)
        assertTrue(pending.canCorrectRating)
    }

    @Test
    fun `la révélation ferme la correction`() {
        val revealed = meal.copy(ratings = listOf(myRating), isRevealed = true)
        assertEquals(MealStage.REVEALED, revealed.stage)
        assertFalse(revealed.canCorrectRating)
    }

    @Test
    fun `sans plat je choisis d'abord, même après la révélation`() {
        val late = meal.copy(people = listOf(MealPerson("ana", "ana")) + people.drop(1))
        assertEquals(MealStage.TO_FILL, late.stage)
        assertEquals(MealStage.TO_FILL, late.copy(isRevealed = true).stage)
    }

    @Test
    fun `un plat ajouté après ma note ne redemande que son goût`() {
        val incomplete = meal.copy(ratings = listOf(myRating.copy(tastes = mapOf("reine" to 4))))
        assertEquals(MealStage.TO_RATE, incomplete.stage)
        assertEquals(MealStage.TO_RATE, incomplete.copy(isRevealed = true).stage)
        assertEquals(listOf(royale), incomplete.dishesToRate)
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
    fun `la révélation part de ma note, finit par l'avis le plus éloigné et donne la moyenne`() {
        val ratings = listOf(ratingOf("ana", 4, 3), ratingOf("ben", 5), ratingOf("chloé", 3))

        val reveal = meal.copy(ratings = ratings).toReveal()

        assertEquals(listOf("ana" to 3.5, "chloé" to 3.0, "ben" to 5.0), reveal.cards.map { it.userId to it.score })
        assertEquals(11.5 / 3, reveal.average ?: 0.0, 0.001)
        assertEquals("ben", reveal.favorite?.userId)
    }

    @Test
    fun `une même note rassemble, et un avis à part se remarque`() {
        val apart = meal.copy(ratings = listOf(ratingOf("ana", 5), ratingOf("ben", 2), ratingOf("chloé", 5))).toReveal()

        assertEquals(listOf(Landing(5, 0, 2), Landing(5, 1, 2), Landing(2, 0, 1)), apart.landings())
        assertEquals("ben", apart.outsider?.userId)
        val spread = meal.copy(ratings = listOf(ratingOf("ana", 5), ratingOf("ben", 1), ratingOf("chloé", 3)))
        assertNull("Personne n'est du même avis", spread.toReveal().outsider)
        val two = listOf(ratingOf("ana", 5), ratingOf("ben", 1))
        assertNull("À deux, aucun n'est à part", meal.copy(ratings = two).toReveal().outsider)
    }

    @Test
    fun `sans note d'une personne ou à égalité, la révélation n'invente rien`() {
        val tie = meal.copy(ratings = listOf(ratingOf("ana", 4), ratingOf("ben", 4))).toReveal()
        assertNull(tie.cards.single { it.userId == "chloé" }.score)
        assertEquals(4.0, tie.average ?: 0.0, 0.0)
        assertNull(tie.favorite)
        assertNull(meal.copy(ratings = listOf(ratingOf("ana", 4))).toReveal().favorite)
    }

    @Test
    fun `le plat qui divise se nomme, à deux points d'écart`() {
        fun verdict(anaScore: Int, benScore: Int): Verdict {
            val ratings = listOf("ana" to anaScore, "ben" to benScore).map { (id, score) ->
                MealRating(id, mapOf("reine" to score), emptyMap())
            }
            return meal.copy(ratings = ratings).verdict()
        }

        assertEquals(Verdict(Mood.SPLIT, reine), verdict(5, 3))
        assertEquals(Verdict(Mood.CLOSE), verdict(5, 4))
        assertEquals(Verdict(Mood.SAME), verdict(5, 5))
        assertEquals(Verdict(Mood.UNKNOWN), meal.verdict())
    }
}

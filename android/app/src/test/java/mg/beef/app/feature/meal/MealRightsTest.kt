package mg.beef.app.feature.meal

import java.time.LocalDateTime
import mg.beef.app.feature.meal.domain.MAX_PHOTOS
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.domain.MealPerson
import mg.beef.app.feature.meal.domain.MealPhoto
import mg.beef.app.feature.meal.domain.MealRating
import mg.beef.app.feature.meal.domain.canClearShare
import mg.beef.app.feature.meal.domain.canDelete
import mg.beef.app.feature.meal.domain.canFill
import mg.beef.app.feature.meal.domain.canJoin
import mg.beef.app.feature.meal.domain.canLeave
import mg.beef.app.feature.meal.domain.photoRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Un bouton que le serveur refuserait ne se montre pas. */
class MealRightsTest {
    private val ana = MealPerson("ana", "Ana")
    private val ben = MealPerson("ben", "Ben")
    private val chloe = MealPerson("chloé", "Chloé")
    private val meal = Meal(
        id = "m1",
        authorId = "ana",
        placeId = "p1",
        placeName = "Su e Giù",
        eatenAt = LocalDateTime.of(2026, 12, 12, 19, 30),
        mode = MealMode.ON_SITE,
        selfId = "ana",
        people = listOf(ana, ben, chloe)
    )

    private fun with(vararg people: MealPerson) = meal.copy(people = people.toList())

    @Test
    fun `on dépanne une personne tant qu'elle n'a pas confirmé ses plats`() {
        assertTrue(meal.canFill("ben"))
        assertTrue(with(ana, ben.copy(filledById = "chloé"), chloe).canFill("ben"))
        assertFalse(with(ana, ben.copy(filledById = "ben"), chloe).canFill("ben"))
        assertFalse(meal.copy(isRevealed = true).canFill("ben"))
        assertFalse(with(ben, chloe).canFill("ben"))
    }

    @Test
    fun `après la révélation, seule ma part jamais confirmée se remplit encore`() {
        val revealed = meal.copy(isRevealed = true)
        val confirmed = ana.copy(filledById = "ana")
        assertTrue(revealed.canFill("ana"))
        assertFalse(revealed.copy(people = listOf(confirmed, ben)).canFill("ana"))
        assertTrue(revealed.copy(people = listOf(confirmed.copy(isSharePending = true), ben)).canFill("ana"))
    }

    @Test
    fun `on ajoute des photos si on y était, jusqu'à vingt`() {
        val photos = List(MAX_PHOTOS) { MealPhoto("f$it", "", "", "ben") }
        assertEquals(MAX_PHOTOS, meal.photoRoom)
        assertEquals(1, meal.copy(photos = photos.drop(1)).photoRoom)
        assertEquals(0, meal.copy(photos = photos).photoRoom)
        assertEquals(0, with(ben, chloe).photoRoom)
        assertEquals("Un ancien repas trop rempli", 0, photoRoom(isPresent = true, photoCount = 21))
    }

    @Test
    fun `ma part se vide tant que je n'ai pas noté`() {
        val filled = with(ana.copy(filledById = "ana"), ben)
        assertTrue(filled.canClearShare)
        assertFalse(filled.copy(isRevealed = true).canClearShare)
        assertFalse(filled.copy(pendingRating = MealRating("ana", emptyMap(), emptyMap())).canClearShare)
        assertFalse(meal.canClearShare)
    }

    @Test
    fun `on se retire si l'on n'a rien rempli et qu'il reste deux personnes`() {
        assertTrue(meal.canLeave)
        assertTrue(with(ana.copy(filledById = "ben"), ben, chloe).canLeave)
        assertFalse(with(ana, ben).canLeave)
        assertFalse(with(ana, ben.copy(filledById = "ana"), chloe).canLeave)
        assertFalse(meal.copy(photos = listOf(MealPhoto("f", "", "", authorId = "ana"))).canLeave)
        assertFalse(meal.copy(isRevealed = true).canLeave)
    }

    @Test
    fun `on rejoint un repas où l'on n'est pas, jusqu'à la révélation`() {
        val outside = with(ben, chloe)
        assertEquals(
            listOf(true, false, false),
            listOf(outside, outside.copy(isRevealed = true), meal).map {
                it.canJoin
            }
        )
    }

    @Test
    fun `seule la personne qui a ouvert supprime, tant qu'aucun autre n'a rien rempli`() {
        assertTrue(meal.canDelete)
        assertTrue(with(ana.copy(filledById = "ana"), ben.copy(filledById = "ana")).canDelete)
        assertFalse(with(ana, ben.copy(filledById = "ben")).canDelete)
        assertFalse(meal.copy(photos = listOf(MealPhoto("f", "", "", authorId = "ben"))).canDelete)
        assertFalse(meal.copy(authorId = "ben").canDelete)
    }
}

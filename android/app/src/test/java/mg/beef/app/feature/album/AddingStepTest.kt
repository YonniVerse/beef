package mg.beef.app.feature.album

import java.time.LocalDateTime
import mg.beef.app.feature.album.domain.AddingStep
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.album.domain.stepFor
import org.junit.Assert.assertEquals
import org.junit.Test

class AddingStepTest {
    private val eatenAt = LocalDateTime.of(2026, 12, 12, 19, 30)
    private val recent = MealPhotos("m2", "Su e Giù", eatenAt, emptyList(), photoRoom = 3)
    private val old = MealPhotos("m1", "Coco Pizza", eatenAt.minusDays(20), emptyList(), photoRoom = 20)
    private val full = MealPhotos("m0", "La Bouffe", eatenAt.minusDays(30), emptyList(), photoRoom = 0)

    @Test
    fun `un seul repas possible ne pose pas de question`() {
        assertEquals(AddingStep.Ready("m1"), listOf(old, full).stepFor(5, mealId = null))
    }

    @Test
    fun `plusieurs repas se proposent, le plus récent d'abord, sans ceux qui sont pleins`() {
        val meals = listOf(recent, old, full)
        assertEquals(AddingStep.ChooseMeal(listOf(recent, old)), meals.stepFor(5, mealId = null))
        assertEquals(AddingStep.Ready("m1"), meals.stepFor(5, "m1"))
    }

    @Test
    fun `trop de photos se dit avant l'envoi`() {
        assertEquals(AddingStep.KeepSome(recent), listOf(recent, old).stepFor(4, "m2"))
        assertEquals(AddingStep.Ready("m2"), listOf(recent, old).stepFor(3, "m2"))
    }

    @Test
    fun `un repas rempli entre-temps n'envoie pas les photos ailleurs`() {
        assertEquals(AddingStep.ChooseMeal(listOf(old)), listOf(old, full).stepFor(1, "m0"))
        assertEquals(AddingStep.NoRoom, listOf(full).stepFor(1, "m0"))
    }
}
